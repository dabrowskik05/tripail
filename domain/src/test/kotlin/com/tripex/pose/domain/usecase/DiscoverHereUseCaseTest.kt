package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.geo.RevealRadiusPolicy
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryFeature
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.location.DomainLocation
import com.tripex.pose.domain.location.LocationConfig
import com.tripex.pose.domain.location.LocationTracker
import com.tripex.pose.domain.repository.GeocodingRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverHereUseCaseTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val trail = FakeUnlockedAreaRepository()
    private val places = Places()

    private val lowicz = Place(
        displayName = "Łowicz",
        latitude = 52.107,
        longitude = 19.945,
        boundingBox = GeoBounds(north = 52.13, south = 52.08, east = 19.99, west = 19.90),
        kind = PlaceKind.Town,
        id = "osm:R1",
    )

    private fun useCase(fix: DomainLocation?) = DiscoverHereUseCase(
        location = Tracker(fix),
        unlockArea = UnlockAreaUseCase(FakeGridH3(), trail),
        autoUnlockCity = AutoUnlockCityUseCase(
            geocoding = Geocoding(lowicz),
            unlockedPlaces = places,
            unlockPlace = UnlockPlaceUseCase(places),
            events = DiscoveryEvents(),
            defaultDispatcher = dispatcher,
        ),
        // No bundle in this test: the passport stays empty, which is what "at sea" looks like.
        stampCountry = StampCountryUseCase(
            boundaries = NoBundle,
            stamps = FakeStamps(),
            h3 = FakeGridH3(),
            events = DiscoveryEvents(),
            language = FakeAppLanguageRepository(),
        ),
    )

    private fun fixAt(lat: Double, lng: Double) = DomainLocation(
        latitude = lat,
        longitude = lng,
        accuracyMeters = 5f,
        elapsedRealtimeNanos = 0L,
        isMock = false,
    )

    @Test
    fun `in the centre of a town the whole town opens`() = runTest(dispatcher) {
        val result = useCase(fixAt(lowicz.latitude, lowicz.longitude))().getOrThrow()

        assertEquals(DiscoverHereUseCase.Result.City("Łowicz", lowicz.latitude, lowicz.longitude), result)
        assertEquals(1, places.stored.value.size)
        assertEquals(1, trail.points.size)
    }

    @Test
    fun `on the edge of a town only the surroundings open`() = runTest(dispatcher) {
        val edge = lowicz.latitude + RevealRadiusPolicy.radiusMeters(lowicz) * 0.8 / 111_320.0

        val result = useCase(fixAt(edge, lowicz.longitude))().getOrThrow()

        assertTrue(result is DiscoverHereUseCase.Result.Area)
        assertTrue(places.stored.value.isEmpty())
        assertEquals(1, trail.points.size)
    }

    @Test
    fun `no position is an error and writes nothing`() = runTest(dispatcher) {
        val result = useCase(null)()

        assertTrue(result.exceptionOrNull() is DiscoverHereUseCase.NoFixException)
        assertTrue(trail.points.isEmpty())
    }

    private object NoBundle : BoundaryGeometrySource {
        override suspend fun rings(level: AdminLevel, id: String): Result<List<Ring>> =
            Result.failure(IllegalStateException())

        override suspend fun feature(level: AdminLevel, id: String): BoundaryFeature? = null

        override suspend fun featureAt(level: AdminLevel, lat: Double, lng: Double): BoundaryFeature? = null
    }

    private class Tracker(private val fix: DomainLocation?) : LocationTracker {
        override fun locationUpdates(config: LocationConfig): Flow<DomainLocation> = emptyFlow()

        override suspend fun currentLocation(): DomainLocation? = fix
    }

    private class Geocoding(private val reverse: Place?) : GeocodingRepository {
        override suspend fun suggest(query: String): Result<List<Place>> = Result.success(emptyList())

        override suspend fun reverseGeocode(lat: Double, lng: Double): Result<Place?> = Result.success(reverse)

        override suspend fun search(query: String): Result<Place> = Result.failure(NoSuchElementException())
    }

    private class Places : UnlockedPlaceRepository {
        val stored = MutableStateFlow<List<UnlockedPlaceRepository.UnlockedPlace>>(emptyList())

        override suspend fun unlock(place: UnlockedPlaceRepository.UnlockedPlace): Boolean {
            stored.value = stored.value + place
            return true
        }

        override suspend fun lock(id: String): Boolean = false

        override suspend fun find(id: String) = stored.value.firstOrNull { it.id == id }

        override fun observeAll(): Flow<List<UnlockedPlaceRepository.UnlockedPlace>> = stored
    }
}
