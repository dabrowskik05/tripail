package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.TrailPoint
import com.tripex.pose.domain.geo.TravelMode
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryFeature
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.location.TrackingSession
import com.tripex.pose.domain.location.TrackingSessionRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResolveStartLevelUseCaseTest {

    private val poland = listOf(listOf(14.1 to 49.0, 24.1 to 49.0, 24.1 to 54.8, 14.1 to 54.8, 14.1 to 49.0))

    /** Poland is everything between 49–55 N and 14–24 E; the rest of the planet is sea. */
    private val bundle = object : BoundaryGeometrySource {
        override suspend fun rings(level: AdminLevel, id: String): Result<List<Ring>> = Result.success(poland)

        override suspend fun feature(level: AdminLevel, id: String): BoundaryFeature? = null

        override suspend fun featureAt(level: AdminLevel, lat: Double, lng: Double): BoundaryFeature? =
            if (lat in 49.0..55.0 && lng in 14.0..24.2) {
                BoundaryFeature(level, "PL", "Poland", "Polska", "PL", "Europe")
            } else {
                null
            }
    }

    private class Session(private val fix: TrackingSession.Fix?) : TrackingSessionRepository {
        override suspend fun load() = TrackingSession(lastFix = fix)
        override suspend fun save(session: TrackingSession) = Unit
        override suspend fun clear() = Unit
    }

    private class NoPlaces : UnlockedPlaceRepository {
        override suspend fun unlock(place: UnlockedPlaceRepository.UnlockedPlace) = true
        override suspend fun lock(id: String) = false
        override suspend fun find(id: String): UnlockedPlaceRepository.UnlockedPlace? = null
        override fun observeAll(): Flow<List<UnlockedPlaceRepository.UnlockedPlace>> = MutableStateFlow(emptyList())
    }

    private fun useCase(fix: TrackingSession.Fix?, trail: FakeUnlockedAreaRepository = FakeUnlockedAreaRepository()) =
        ResolveStartLevelUseCase(Session(fix), trail, NoPlaces(), bundle)

    @Test
    fun `a fix in Poland opens on Poland`() = runTest {
        val start = useCase(TrackingSession.Fix(52.23, 21.01, 0L))()

        assertTrue(start is StartLevel.Country)
        start as StartLevel.Country
        assertEquals("PL", start.iso2)
        assertEquals("Europe", start.continentId)
    }

    @Test
    fun `without a fix the newest trail point decides`() = runTest {
        val trail = FakeUnlockedAreaRepository(
            listOf(
                1L to TrailPoint(10.0, 10.0, TravelMode.WALK, 1L, discoveredAt = 1L),
                2L to TrailPoint(50.06, 19.94, TravelMode.WALK, 2L, discoveredAt = 5L),
            ),
        )

        assertTrue(useCase(fix = null, trail = trail)() is StartLevel.Country)
    }

    @Test
    fun `nothing known opens on the world`() = runTest {
        assertEquals(StartLevel.World, useCase(fix = null)())
    }

    @Test
    fun `a position at sea opens on the world`() = runTest {
        assertEquals(StartLevel.World, useCase(TrackingSession.Fix(0.0, -30.0, 0L))())
    }
}
