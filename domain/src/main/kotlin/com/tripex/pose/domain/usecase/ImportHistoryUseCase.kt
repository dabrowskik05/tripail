package com.tripex.pose.domain.usecase

import com.tripex.pose.core.di.IoDispatcher
import com.tripex.pose.domain.geo.H3Converter
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.importer.ImportStateRepository
import com.tripex.pose.domain.importer.ImportedPoint
import com.tripex.pose.domain.importer.PhotoLocationSource
import com.tripex.pose.domain.importer.TimelineFileParser
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * Brings the past into the map (E9): photos with a position, or an export of the Google
 * timeline. Everything is read on the phone and nothing leaves it.
 *
 * ```
 * read ──► thin ──► sort by time ──► split into trips ──► corridors on the trail
 *                                  └► busy places ──► towns (1 request/s)
 *                                  └► every ~250 km² ──► passport stamps (quiet)
 * ```
 *
 * Cancelling the collector stops the import where it is. What was written stays: every step is
 * additive, so a half import is simply a smaller one.
 */
@Singleton
class ImportHistoryUseCase
    @Inject
    constructor(
        private val unlockArea: UnlockAreaUseCase,
        private val autoUnlockCity: AutoUnlockCityUseCase,
        private val stampCountry: StampCountryUseCase,
        private val h3: H3Converter,
        private val state: ImportStateRepository,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        sealed interface Progress {
            data class ReadingPhotos(val done: Int, val total: Int) : Progress

            /** The size of a timeline file is not known in advance, so there is nothing to count. */
            data object ReadingFile : Progress

            /** Writing the trail. The map is redrawn once afterwards, which can take a moment. */
            data object Drawing : Progress

            data class FindingCities(val done: Int, val total: Int) : Progress

            data class Finished(val summary: Summary) : Progress
        }

        /**
         * @param newPlaces points added to the trail — "places" in the player's words.
         * @param offline the town search had to be skipped because the geocoder was unreachable.
         */
        data class Summary(
            val newPlaces: Int,
            val cities: Int,
            val countries: Int,
            val offline: Boolean,
        )

        /** Photos added since the last time; the first run takes all of them. */
        fun fromPhotos(source: PhotoLocationSource): Flow<Progress> = import { sink ->
            val startedAt = System.currentTimeMillis()
            source.read(
                sinceMs = state.lastPhotoImportAt(),
                onTotal = { total -> photosTotal(total) },
                onProgress = { done -> photosDone(done) },
                sink = sink,
            )
            // Remembered only for a run that read everything: a cancelled one must be repeatable.
            state.setLastPhotoImportAt(startedAt)
        }

        /** A Google timeline export, opened by [open] on the reading thread. */
        fun fromTimeline(parser: TimelineFileParser, open: () -> InputStream): Flow<Progress> = import { sink ->
            send(Progress.ReadingFile)
            open().use { parser.parse(it, sink) }
        }

        private fun import(
            read: suspend ImportScope.(sink: (ImportedPoint) -> Unit) -> Unit,
        ): Flow<Progress> = channelFlow {
            val buffer = PointBuffer()
            val scope = ImportScope(this)
            scope.read { point ->
                buffer.add(point)
                // A cancelled import must not carry on reading a 100 MB file to the end.
                ensureActive()
            }

            send(Progress.Drawing)
            buffer.sortByTime()
            val written = writeTrail(buffer)
            val busy = busyPlaces(buffer)

            var cities = 0
            var offline = false
            val candidates = busy.towns
            for ((index, candidate) in candidates.withIndex()) {
                send(Progress.FindingCities(index, candidates.size))
                when (autoUnlockCity(candidate.latitude, candidate.longitude, announce = false)) {
                    is AutoUnlockCityUseCase.Result.Unlocked -> cities++
                    AutoUnlockCityUseCase.Result.Offline -> {
                        offline = true
                        break
                    }
                    else -> Unit
                }
                // The geocoder's terms: one request a second.
                delay(GEOCODER_PAUSE_MS)
            }

            var countries = 0
            for (area in busy.areas) {
                ensureActive()
                if (stampCountry(area.latitude, area.longitude, atMs = area.firstAtMs, announce = false) != null) {
                    countries++
                }
            }

            send(Progress.Finished(Summary(written, cities, countries, offline)))
        }.flowOn(ioDispatcher)

        /** The reading step may report progress; this is the part of the channel it is given. */
        class ImportScope internal constructor(private val producer: ProducerScope<Progress>) {
            private var total = 0

            suspend fun send(progress: Progress) = producer.send(progress)

            fun photosTotal(count: Int) {
                total = count
                producer.trySend(Progress.ReadingPhotos(0, count))
            }

            /** Progress is a courtesy: when the screen is slower than the reader, a step is dropped. */
            fun photosDone(count: Int) {
                producer.trySend(Progress.ReadingPhotos(count, total))
            }
        }

        private suspend fun writeTrail(buffer: PointBuffer): Int = withContext(ioDispatcher) {
            val splitter = TripSplitter()
            val batch = ArrayList<Pair<Long, List<Triple<Double, Double, Long>>>>()
            var batchPoints = 0
            var written = 0
            suspend fun flush() {
                if (batch.isEmpty()) return
                written += unlockArea.importPaths(batch.toList())
                batch.clear()
                batchPoints = 0
            }
            suspend fun drain() {
                for (trip in splitter.takeFinished()) {
                    batch += trip
                    batchPoints += trip.second.size
                    if (batchPoints >= BATCH_POINTS) flush()
                }
            }
            for (i in 0 until buffer.size) {
                splitter.add(buffer.latitude(i), buffer.longitude(i), buffer.at(i))
                drain()
            }
            splitter.finish()
            drain()
            flush()
            written
        }

        private class Busy(val towns: List<Spot>, val areas: List<Spot>)

        /** A place worth a look: where it is, and when the player first got there. */
        private class Spot(val latitude: Double, val longitude: Double, val firstAtMs: Long)

        /**
         * Which towns to look up and which countries to check, from what was read.
         *
         * A town is a resolution-6 cell (~36 km²) holding at least [MIN_TOWN_POINTS] points or a
         * stay; the busiest [MAX_TOWNS] are taken. Countries are checked once per resolution-5 cell
         * (~250 km²) instead of once per point — a lookup costs milliseconds, a history has
         * millions of points.
         */
        private fun busyPlaces(buffer: PointBuffer): Busy {
            class Sum(var count: Int = 0, var lat: Double = 0.0, var lng: Double = 0.0, var visit: Boolean = false)
            val towns = HashMap<Long, Sum>()
            val areas = LinkedHashMap<Long, Spot>()
            for (i in 0 until buffer.size) {
                val lat = buffer.latitude(i)
                val lng = buffer.longitude(i)
                val cell = runCatching { h3.cellAt(lat, lng) }.getOrNull() ?: continue
                val town = towns.getOrPut(h3.parentOf(cell, TOWN_RESOLUTION)) { Sum() }
                town.count++
                town.lat += lat
                town.lng += lng
                town.visit = town.visit || buffer.isVisit(i)
                areas.getOrPut(h3.parentOf(cell, AREA_RESOLUTION)) { Spot(lat, lng, buffer.at(i)) }
            }
            val best = towns.values
                .filter { it.count >= MIN_TOWN_POINTS || it.visit }
                .sortedByDescending { it.count }
                .take(MAX_TOWNS)
                .map { Spot(it.lat / it.count, it.lng / it.count, 0L) }
            // Oldest first, so that a stamp's date is the first visit and not a later one.
            return Busy(best, areas.values.sortedBy { it.firstAtMs }.take(MAX_AREAS))
        }

        /**
         * The points of one history, thinned as they arrive and sorted afterwards.
         *
         * A timeline can hold millions of readings a minute apart; keeping each as an object would
         * need hundreds of megabytes. Three primitive arrays need a few dozen.
         */
        internal class PointBuffer {
            private var lat = IntArray(INITIAL)
            private var lng = IntArray(INITIAL)
            private var at = LongArray(INITIAL)
            private var visit = BooleanArray(INITIAL)
            var size = 0
                private set

            fun add(point: ImportedPoint) {
                if (point.latitude !in -MAX_LAT..MAX_LAT || point.longitude !in -MAX_LNG..MAX_LNG) return
                // Null island: a device that had no position wrote zeros.
                if (point.latitude == 0.0 && point.longitude == 0.0) return
                if (size > 0 && !point.visit) {
                    val last = size - 1
                    val near = TrailCorridor.distanceMeters(
                        latitude(last), longitude(last), point.latitude, point.longitude,
                    ) < THIN_DISTANCE_M
                    if (near && kotlin.math.abs(point.atMs - at[last]) < THIN_TIME_MS) return
                }
                if (size == lat.size) grow()
                lat[size] = (point.latitude * E7).toInt()
                lng[size] = (point.longitude * E7).toInt()
                at[size] = point.atMs
                visit[size] = point.visit
                size++
            }

            fun latitude(i: Int): Double = lat[i] / E7
            fun longitude(i: Int): Double = lng[i] / E7
            fun at(i: Int): Long = at[i]
            fun isVisit(i: Int): Boolean = visit[i]

            /** Most exports are already in order; only a shuffled one pays for sorting. */
            fun sortByTime() {
                if ((1 until size).all { at[it - 1] <= at[it] }) return
                val order = (0 until size).sortedBy { at[it] }
                lat = IntArray(size) { lat[order[it]] }
                lng = IntArray(size) { lng[order[it]] }
                visit = BooleanArray(size) { visit[order[it]] }
                at = LongArray(size) { at[order[it]] }
            }

            private fun grow() {
                val bigger = size * 2
                lat = lat.copyOf(bigger)
                lng = lng.copyOf(bigger)
                at = at.copyOf(bigger)
                visit = visit.copyOf(bigger)
            }

            private companion object {
                const val INITIAL = 1_024
                const val E7 = 1e7
                const val MAX_LAT = 90.0
                const val MAX_LNG = 180.0
                const val THIN_DISTANCE_M = 80.0
                const val THIN_TIME_MS = 10 * 60_000L
            }
        }

        private companion object {
            const val TOWN_RESOLUTION = 6
            const val AREA_RESOLUTION = 5
            const val MIN_TOWN_POINTS = 3
            const val MAX_TOWNS = 200
            const val MAX_AREAS = 1_500
            const val GEOCODER_PAUSE_MS = 1_000L
            const val BATCH_POINTS = 500
        }
    }

/**
 * Cuts a sorted stream of positions into trips: a gap of more than 2 km or 10 minutes starts a
 * new one. Without this an import would be a cloud of dots; with it, it looks like the corridors
 * of a trip made today.
 */
internal class TripSplitter {
    private var current = ArrayList<Triple<Double, Double, Long>>()
    private val finished = ArrayList<Pair<Long, List<Triple<Double, Double, Long>>>>()
    private var lastId = 0L

    fun add(latitude: Double, longitude: Double, atMs: Long) {
        val last = current.lastOrNull()
        if (last != null) {
            val far = TrailCorridor.distanceMeters(last.first, last.second, latitude, longitude) > MAX_GAP_M
            val late = atMs - last.third > MAX_GAP_MS
            if (far || late) close()
        }
        current += Triple(latitude, longitude, atMs)
    }

    fun finish() = close()

    /** Trips that are complete, each with the id it was given. The list is emptied. */
    fun takeFinished(): List<Pair<Long, List<Triple<Double, Double, Long>>>> {
        val out = ArrayList(finished)
        finished.clear()
        return out
    }

    private fun close() {
        if (current.isEmpty()) return
        // The start time identifies a trip; the max keeps ids distinct when two start together.
        lastId = maxOf(current.first().third, lastId + 1)
        finished += lastId to current
        current = ArrayList()
    }

    companion object {
        const val MAX_GAP_M = 2_000.0
        const val MAX_GAP_MS = 10 * 60_000L
    }
}
