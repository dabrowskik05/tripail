package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.geo.TrailPoint
import com.tripex.pose.domain.geo.TravelMode
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryFeature
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.importer.ImportStateRepository
import com.tripex.pose.domain.importer.ImportedPoint
import com.tripex.pose.domain.importer.PhotoLocationSource
import com.tripex.pose.domain.importer.TimelineFileParser
import com.tripex.pose.domain.repository.GeocodingRepository
import com.tripex.pose.domain.usecase.ImportHistoryUseCase.Progress
import java.io.ByteArrayInputStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportHistoryUseCaseTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val trail = FakeUnlockedAreaRepository()
    private val places = FakeUnlockedPlaceRepository()
    private val stamps = FakeStamps()
    private val state = FakeImportState()

    private val krakow = Place(
        displayName = "Kraków",
        latitude = 50.0647,
        longitude = 19.9450,
        boundingBox = GeoBounds(north = 50.12, south = 50.00, east = 20.05, west = 19.80),
        kind = PlaceKind.City,
        id = "osm:R1",
    )

    private fun useCase(
        geocoding: GeocodingRepository = Geocoding(Result.success(null)),
        events: DiscoveryEvents = DiscoveryEvents(),
    ): ImportHistoryUseCase {
        val h3 = FakeGridH3()
        return ImportHistoryUseCase(
            unlockArea = UnlockAreaUseCase(h3, trail),
            autoUnlockCity = AutoUnlockCityUseCase(
                geocoding = geocoding,
                unlockedPlaces = places,
                unlockPlace = UnlockPlaceUseCase(places),
                events = events,
                defaultDispatcher = dispatcher,
            ),
            stampCountry = StampCountryUseCase(
                boundaries = NoBundle,
                stamps = stamps,
                h3 = h3,
                events = DiscoveryEvents(),
                language = FakeAppLanguageRepository(),
            ),
            h3 = h3,
            state = state,
            ioDispatcher = dispatcher,
        )
    }

    private fun photos(vararg points: ImportedPoint) = object : PhotoLocationSource {
        var askedSince = -1L

        override suspend fun read(
            sinceMs: Long,
            onTotal: (Int) -> Unit,
            onProgress: (Int) -> Unit,
            sink: (ImportedPoint) -> Unit,
        ) {
            askedSince = sinceMs
            onTotal(points.size)
            points.forEachIndexed { index, point ->
                sink(point)
                onProgress(index + 1)
            }
        }
    }

    private fun point(lat: Double, lng: Double, minute: Long, visit: Boolean = false) =
        ImportedPoint(lat, lng, START + minute * MINUTE, visit)

    // --- TripSplitter ---

    @Test
    fun `a gap over two kilometres or ten minutes starts a new trip`() {
        val splitter = TripSplitter()
        splitter.add(50.000, 19.0, START)
        splitter.add(50.005, 19.0, START + MINUTE) // 550 m, 1 min: same trip
        splitter.add(50.100, 19.0, START + 2 * MINUTE) // 11 km: new trip
        splitter.add(50.101, 19.0, START + 20 * MINUTE) // 110 m but 18 min later: new trip
        splitter.finish()

        val trips = splitter.takeFinished()

        assertEquals(listOf(2, 1, 1), trips.map { it.second.size })
        assertEquals("ids must differ", 3, trips.map { it.first }.toSet().size)
        assertEquals(trips.map { it.first }.sorted(), trips.map { it.first })
    }

    @Test
    fun `two trips starting in the same millisecond still get different ids`() {
        val splitter = TripSplitter()
        splitter.add(50.0, 19.0, START)
        splitter.add(51.0, 19.0, START)
        splitter.finish()

        assertEquals(2, splitter.takeFinished().map { it.first }.toSet().size)
    }

    // --- Import ---

    @Test
    fun `photos become corridors and single points`() = runTest(dispatcher) {
        val events = useCase().fromPhotos(
            photos(
                point(50.000, 19.0, 0),
                point(50.005, 19.0, 1),
                point(51.000, 20.0, 2), // far away: a trip of its own
            ),
        ).toList()

        val summary = (events.last() as Progress.Finished).summary
        assertEquals(3, summary.newPlaces)
        assertEquals(3, trail.points.size)
        assertTrue(trail.points.all { it.mode == TravelMode.UNKNOWN })
        val corridor = trail.points.filter { it.segmentId > 0 }
        assertEquals("the two nearby photos share a trip", 2, corridor.size)
        assertEquals(1, corridor.map { it.segmentId }.toSet().size)
        assertEquals("the lone photo is a stand-alone point", 1, trail.points.count { it.segmentId == TrailPoint.SEGMENT_SINGLE })
    }

    @Test
    fun `points arriving out of order are sorted by time first`() = runTest(dispatcher) {
        useCase().fromPhotos(
            photos(
                point(50.010, 19.0, 2),
                point(50.000, 19.0, 0),
                point(50.005, 19.0, 1),
            ),
        ).toList()

        val ordered = trail.points.filter { it.segmentId > 0 }.sortedBy { it.discoveredAt }
        assertEquals(listOf(50.000, 50.005, 50.010), ordered.map { Math.round(it.latitude * 1000) / 1000.0 })
        assertEquals(1, ordered.map { it.segmentId }.toSet().size)
    }

    @Test
    fun `importing the same history twice adds nothing the second time`() = runTest(dispatcher) {
        val source = photos(point(50.000, 19.0, 0), point(50.005, 19.0, 1))

        useCase().fromPhotos(source).toList()
        val second = useCase().fromPhotos(source).toList().last() as Progress.Finished

        assertEquals(0, second.summary.newPlaces)
        assertEquals(2, trail.points.size)
    }

    @Test
    fun `a position of zero and zero is ignored`() = runTest(dispatcher) {
        val summary = (useCase().fromPhotos(photos(point(0.0, 0.0, 0), point(50.0, 19.0, 1))).toList().last()
            as Progress.Finished).summary

        assertEquals(1, summary.newPlaces)
    }

    @Test
    fun `photos are read only from where the last import stopped`() = runTest(dispatcher) {
        state.lastPhoto = 123L
        val source = photos(point(50.0, 19.0, 0))

        useCase().fromPhotos(source).toList()

        assertEquals(123L, source.askedSince)
        assertTrue("the next run starts from now", state.lastPhoto > 123L)
    }

    @Test
    fun `a stay in a town opens the town without celebrating it`() = runTest(dispatcher) {
        val events = DiscoveryEvents()
        val seen = mutableListOf<Any>()
        backgroundScope.launch { events.events.collect { seen += it } }

        val summary = (useCase(Geocoding(Result.success(krakow)), events).fromPhotos(
            photos(point(krakow.latitude, krakow.longitude, 0, visit = true)),
        ).toList().last() as Progress.Finished).summary

        assertEquals(1, summary.cities)
        assertEquals(1, places.places.value.size)
        assertTrue("nobody is told about it one by one", seen.isEmpty())
    }

    @Test
    fun `without a connection the town search is skipped and the import says so`() = runTest(dispatcher) {
        val summary = (useCase(Geocoding(Result.failure(java.io.IOException("offline")))).fromPhotos(
            photos(point(50.0, 19.0, 0, visit = true), point(50.005, 19.0, 1)),
        ).toList().last() as Progress.Finished).summary

        assertTrue(summary.offline)
        assertEquals(0, summary.cities)
        assertEquals("the trail is written regardless", 2, summary.newPlaces)
    }

    @Test
    fun `a timeline file goes through the same pipeline`() = runTest(dispatcher) {
        val parser = object : TimelineFileParser {
            override fun parse(input: java.io.InputStream, sink: (ImportedPoint) -> Unit) {
                sink(point(50.0, 19.0, 0))
                sink(point(50.005, 19.0, 1))
            }
        }

        val events = useCase().fromTimeline(parser) { ByteArrayInputStream(ByteArray(0)) }.toList()

        assertTrue(events.first() is Progress.ReadingFile)
        assertEquals(2, (events.last() as Progress.Finished).summary.newPlaces)
    }

    @Test
    fun `a long list of photos reports progress`() = runTest(dispatcher) {
        val events = useCase().fromPhotos(photos(point(50.0, 19.0, 0), point(50.005, 19.0, 1))).toList()

        val reading = events.filterIsInstance<Progress.ReadingPhotos>()
        assertEquals(Progress.ReadingPhotos(0, 2), reading.first())
        assertEquals(Progress.ReadingPhotos(2, 2), reading.last())
    }

    // --- fakes ---

    private class Geocoding(private val reverse: Result<Place?>) : GeocodingRepository {
        override suspend fun suggest(query: String): Result<List<Place>> = Result.success(emptyList())
        override suspend fun reverseGeocode(lat: Double, lng: Double): Result<Place?> = reverse
        override suspend fun search(query: String): Result<Place> = Result.failure(NoSuchElementException())
    }

    private object NoBundle : BoundaryGeometrySource {
        override suspend fun rings(level: AdminLevel, id: String): Result<List<Ring>> =
            Result.failure(IllegalStateException())

        override suspend fun feature(level: AdminLevel, id: String): BoundaryFeature? = null

        override suspend fun featureAt(level: AdminLevel, lat: Double, lng: Double): BoundaryFeature? = null
    }

    private class FakeImportState : ImportStateRepository {
        var lastPhoto = 0L
        var cardHandled = false

        override suspend fun lastPhotoImportAt() = lastPhoto
        override suspend fun setLastPhotoImportAt(atMs: Long) {
            lastPhoto = atMs
        }

        override suspend fun isImportCardHandled() = cardHandled
        override suspend fun markImportCardHandled() {
            cardHandled = true
        }
    }

    private companion object {
        const val START = 1_700_000_000_000L
        const val MINUTE = 60_000L
    }
}
