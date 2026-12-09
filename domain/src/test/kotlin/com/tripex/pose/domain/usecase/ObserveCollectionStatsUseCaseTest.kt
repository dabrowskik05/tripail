package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.domain.geo.TrailPoint
import com.tripex.pose.domain.geo.TravelMode
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.AreaKey
import com.tripex.pose.domain.geo.atlas.BoundaryFeature
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import com.tripex.pose.domain.repository.UnlockedRegionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A tiny world on the test grid: Poland is everything west of 20°E, split at 50°N into a north
 * and a south region and with a third region nobody has been to; Czechia is the rest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCollectionStatsUseCaseTest {

    private val dispatcher = StandardTestDispatcher()
    private val h3 = FakeGridH3()

    private val places = FakeUnlockedPlaceRepository()
    private val regions = FakeUnlockedRegionRepository()
    private val stamps = FakeStamps()
    private val trail = FakeUnlockedAreaRepository()

    private val useCase = ObserveCollectionStatsUseCase(
        boundaries = World,
        placeRepository = places,
        regionRepository = regions,
        trail = trail,
        stamps = stamps,
        h3 = h3,
        defaultDispatcher = dispatcher,
    )

    @Test
    fun `a country counts the cities whose centre lies inside it`() = runTest(dispatcher) {
        places.places.value = listOf(
            place("a", lat = 52.0, lng = 19.0), // Poland, north
            place("b", lat = 49.5, lng = 18.0), // Poland, south
            place("c", lat = 50.0, lng = 21.0), // Czechia
        )

        val stats = settled(AreaKey.Country("PL")) { it.cities == 2 }

        assertEquals(2, stats.cities)
    }

    @Test
    fun `a country counts a region once the trail has touched it`() = runTest(dispatcher) {
        walk(lat = 52.0, lng = 19.0)

        val stats = settled(AreaKey.Country("PL")) { it.regionsVisited == 1 }

        assertEquals(1, stats.regionsVisited)
        assertEquals("the denominator is every region of the country", 3, stats.regionsTotal)
    }

    @Test
    fun `walking in the neighbouring country does not count`() = runTest(dispatcher) {
        walk(lat = 50.0, lng = 21.0)

        val stats = settled(AreaKey.Country("PL")) { it.regionsTotal == 3 }

        assertEquals(0, stats.regionsVisited)
    }

    @Test
    fun `cities and hand-revealed regions add regions the trail never touched`() = runTest(dispatcher) {
        walk(lat = 52.0, lng = 19.0) // north
        places.places.value = listOf(place("b", lat = 49.5, lng = 18.0)) // south
        regions.regions.value = listOf(UnlockedRegionRepository.UnlockedRegion(AdminLevel.Adm1, "PL-M", 0L))

        val stats = settled(AreaKey.Country("PL")) { it.regionsVisited == 3 }

        assertEquals(3, stats.regionsVisited)
    }

    @Test
    fun `an empty trail gives zeros, not nothing`() = runTest(dispatcher) {
        val stats = settled(AreaKey.Country("PL")) { true }

        assertEquals(CollectionStats(regionsTotal = 3), stats)
    }

    @Test
    fun `a region counts only its own cities`() = runTest(dispatcher) {
        places.places.value = listOf(
            place("a", lat = 52.0, lng = 19.0),
            place("a2", lat = 51.0, lng = 18.0),
            place("b", lat = 49.5, lng = 18.0),
        )

        val stats = settled(AreaKey.Region("PL-N")) { it.cities == 2 }

        assertEquals(2, stats.cities)
    }

    @Test
    fun `a continent counts the stamps lying on it`() = runTest(dispatcher) {
        stamps.add("PL", 1L)
        stamps.add("CZ", 2L)

        assertEquals(2, settled(AreaKey.Continent(ContinentId.Europe)) { it.countries == 2 }.countries)
        assertEquals(0, settled(AreaKey.Continent(ContinentId.Asia)) { true }.countries)
    }

    private suspend fun settled(area: AreaKey, until: (CollectionStats) -> Boolean): CollectionStats =
        withTimeout(TIMEOUT_MS) { useCase(area).first(until) }

    private fun walk(lat: Double, lng: Double) {
        val cell = h3.cellAt(lat, lng)
        trail.stored.value = trail.stored.value +
            (cell to TrailPoint(lat, lng, TravelMode.WALK, 1L, 0L))
    }

    private fun place(id: String, lat: Double, lng: Double) = UnlockedPlaceRepository.UnlockedPlace(
        id = id,
        name = id,
        latitude = lat,
        longitude = lng,
        radiusMeters = 1_000.0,
        unlockedAt = 0L,
    )

    private object World : BoundaryGeometrySource {
        private val poland: Ring = listOf(14.0 to 49.0, 20.0 to 49.0, 20.0 to 55.0, 14.0 to 55.0, 14.0 to 49.0)

        override suspend fun rings(level: AdminLevel, id: String): Result<List<Ring>> =
            if (level == AdminLevel.Adm0 && id == "PL") Result.success(listOf(poland)) else Result.failure(Exception())

        override suspend fun feature(level: AdminLevel, id: String): BoundaryFeature? =
            if (level == AdminLevel.Adm0) country(id) else null

        override suspend fun featureAt(level: AdminLevel, lat: Double, lng: Double): BoundaryFeature? {
            val iso2 = if (lng < 20.0) "PL" else "CZ"
            return when (level) {
                AdminLevel.Adm0 -> country(iso2)
                AdminLevel.Adm1 -> BoundaryFeature(
                    level = level,
                    id = if (iso2 == "CZ") "CZ-1" else if (lat >= 50.0) "PL-N" else "PL-S",
                    name = "region",
                    namePl = null,
                    countryIso2 = iso2,
                )
            }
        }

        override suspend fun regionIds(countryIso2: String): List<String> =
            if (countryIso2 == "PL") listOf("PL-N", "PL-S", "PL-M") else listOf("CZ-1")

        private fun country(iso2: String) = BoundaryFeature(
            level = AdminLevel.Adm0,
            id = iso2,
            name = iso2,
            namePl = null,
            countryIso2 = null,
            continentId = ContinentId.Europe.name,
        )
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
