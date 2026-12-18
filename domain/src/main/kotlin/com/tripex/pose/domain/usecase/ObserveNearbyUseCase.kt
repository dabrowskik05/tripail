package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.H3Config
import com.tripex.pose.domain.geo.H3Converter
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.geo.TravelMode
import com.tripex.pose.domain.repository.NearbyPlace
import com.tripex.pose.domain.repository.NearbyRepository
import com.tripex.pose.domain.repository.UnlockedAreaRepository
import com.tripex.pose.domain.settings.AppLanguageRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** A [NearbyPlace] with how far it is from where the player asked. */
data class NearbyItem(val place: NearbyPlace, val distanceMeters: Double)

/**
 * "Nearby / what to see" (E10): one list for two questions.
 *
 * - **Around the player** — the places worth walking to that the map has not shown yet: five
 *   searches (the spot and four points 20 km north, east, south and west), merged, and only what
 *   lies outside the discovered ground. Nothing here tells you what you have already seen.
 * - **Around a town** — the sights of a town already discovered, so nothing is filtered out.
 *
 * Wikipedia also knows streets, schools and bus stops. A result with neither a picture nor a
 * description is almost always one of those and is dropped.
 */
class ObserveNearbyUseCase
    @Inject
    constructor(
        private val nearby: NearbyRepository,
        private val trail: UnlockedAreaRepository,
        private val h3: H3Converter,
        private val language: AppLanguageRepository,
    ) {

        suspend fun aroundPlayer(latitude: Double, longitude: Double): Result<List<NearbyItem>> =
            search(latitude, longitude, onlyUndiscovered = true, probes = probesAround(latitude, longitude))

        suspend fun aroundTown(latitude: Double, longitude: Double): Result<List<NearbyItem>> =
            search(latitude, longitude, onlyUndiscovered = false, probes = listOf(latitude to longitude))

        private suspend fun search(
            latitude: Double,
            longitude: Double,
            onlyUndiscovered: Boolean,
            probes: List<Pair<Double, Double>>,
        ): Result<List<NearbyItem>> {
            val lang = language.observe().first()
            val merged = LinkedHashMap<String, NearbyPlace>()
            var failure: Throwable? = null
            for ((lat, lng) in probes) {
                nearby.around(lat, lng, RADIUS_M, lang)
                    .onSuccess { places -> places.forEach { merged.putIfAbsent(it.title, it) } }
                    .onFailure { failure = it }
            }
            // One probe failing is a thinner list; all of them failing is "no internet".
            if (merged.isEmpty() && failure != null) return Result.failure(checkNotNull(failure))

            val items = merged.values
                .filter { it.thumbnailUrl != null || it.description != null }
                .filterNot { isAdministrative(it.description) }
                .filter { !onlyUndiscovered || !isDiscovered(it) }
                .map { NearbyItem(it, TrailCorridor.distanceMeters(latitude, longitude, it.latitude, it.longitude)) }
                .sortedBy { it.distanceMeters }
                .take(MAX_ITEMS)
            return Result.success(items)
        }

        /**
         * Around a village Wikipedia answers with its county, its municipality and its diocese —
         * all of which have a description and none of which is somewhere to go. Judged by how the
         * description begins ("Village in…", "County in…"), in both languages.
         */
        private fun isAdministrative(description: String?): Boolean {
            val text = description?.trim()?.lowercase() ?: return false
            return ADMINISTRATIVE_WORDS.any { text.startsWith(it) || text.contains(" $it in ") }
        }

        private suspend fun isDiscovered(place: NearbyPlace): Boolean {
            val cell = runCatching {
                h3.parentOf(h3.cellAt(place.latitude, place.longitude), H3Config.TRAIL_RESOLUTION)
            }.getOrNull() ?: return false
            return trail.isKnown(cell, TravelMode.UNKNOWN)
        }

        private fun probesAround(latitude: Double, longitude: Double): List<Pair<Double, Double>> {
            val dLat = SPREAD_KM / KM_PER_DEGREE
            val dLng = dLat / kotlin.math.cos(Math.toRadians(latitude)).coerceAtLeast(MIN_COS)
            return listOf(
                latitude to longitude,
                (latitude + dLat) to longitude,
                latitude to (longitude + dLng),
                (latitude - dLat) to longitude,
                latitude to (longitude - dLng),
            )
        }

        companion object {
            const val RADIUS_M = 10_000
            const val MAX_ITEMS = 10
            private const val SPREAD_KM = 20.0
            private const val KM_PER_DEGREE = 111.32
            private const val MIN_COS = 0.1
            private val ADMINISTRATIVE_WORDS = listOf(
                "village", "hamlet", "gmina", "county", "municipality", "diocese", "district", "commune",
                "province", "voivodeship", "wieś", "osada", "powiat", "diecezja", "województwo", "dzielnica",
            )
        }
    }
