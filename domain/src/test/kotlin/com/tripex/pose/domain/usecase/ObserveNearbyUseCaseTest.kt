package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.TrailPoint
import com.tripex.pose.domain.geo.TravelMode
import com.tripex.pose.domain.repository.NearbyPlace
import com.tripex.pose.domain.repository.NearbyRepository
import com.tripex.pose.domain.settings.AppLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveNearbyUseCaseTest {

    private val h3 = FakeGridH3()
    private val trail = FakeUnlockedAreaRepository()
    private val repository = FakeNearby()

    private val useCase = ObserveNearbyUseCase(repository, trail, h3, FakeAppLanguageRepository())

    private fun place(title: String, lat: Double, lng: Double = 19.0, thumb: String? = "t", about: String? = "d") =
        NearbyPlace(title, lat, lng, about, thumb)

    @Test
    fun `around the player only places outside the discovered ground are listed`() = runTest {
        // A known cell: the player has already been at 50.000, 19.000.
        trail.stored.value = listOf(h3.cellAt(50.0, 19.0) to TrailPoint(50.0, 19.0, TravelMode.WALK, 1L, 0L))
        repository.answer = listOf(place("Seen", 50.0), place("Unseen", 50.05))

        val titles = useCase.aroundPlayer(50.0, 19.0).getOrThrow().map { it.place.title }

        assertEquals(listOf("Unseen"), titles)
    }

    @Test
    fun `around a town nothing is filtered out - it is already discovered`() = runTest {
        trail.stored.value = listOf(h3.cellAt(50.0, 19.0) to TrailPoint(50.0, 19.0, TravelMode.WALK, 1L, 0L))
        repository.answer = listOf(place("Seen", 50.0), place("Unseen", 50.05))

        assertEquals(2, useCase.aroundTown(50.0, 19.0).getOrThrow().size)
    }

    @Test
    fun `the nearest come first and there are never more than ten`() = runTest {
        repository.answer = (1..15).map { place("P$it", 50.0 + it * 0.01) }.reversed()

        val items = useCase.aroundTown(50.0, 19.0).getOrThrow()

        assertEquals(10, items.size)
        assertEquals("P1", items.first().place.title)
        assertTrue(items.zipWithNext().all { (a, b) -> a.distanceMeters <= b.distanceMeters })
    }

    @Test
    fun `a result with neither a picture nor a description is a street, not a sight`() = runTest {
        repository.answer = listOf(
            place("Bus stop", 50.01, thumb = null, about = null),
            place("Castle", 50.02, thumb = null, about = "castle"),
            place("Square", 50.03, thumb = "t", about = null),
        )

        assertEquals(listOf("Castle", "Square"), useCase.aroundTown(50.0, 19.0).getOrThrow().map { it.place.title })
    }

    @Test
    fun `counties, municipalities and villages are administration, not sights`() = runTest {
        repository.answer = listOf(
            place("Łowicz County", 50.01, about = "County in Łódź Voivodeship, Poland"),
            place("Bocheń", 50.02, about = "Village in Łódź Voivodeship, Poland"),
            place("Diocese of Łowicz", 50.03, about = "Roman Catholic diocese in Poland"),
            place("Gmina Łowicz", 50.04, about = "Gmina in Łódź Voivodeship, Poland"),
            place("Siena Cathedral", 50.05, about = "Medieval church in Tuscany, Italy"),
            place("Palio", 50.06, about = "Horse race held twice each year in Siena"),
        )

        assertEquals(
            listOf("Siena Cathedral", "Palio"),
            useCase.aroundTown(50.0, 19.0).getOrThrow().map { it.place.title },
        )
    }

    @Test
    fun `around the player five searches are made and the same place is listed once`() = runTest {
        repository.answer = listOf(place("Same", 50.1))

        val items = useCase.aroundPlayer(50.0, 19.0).getOrThrow()

        assertEquals(5, repository.calls)
        assertEquals(1, items.size)
    }

    @Test
    fun `no connection is a failure, a single bad search is not`() = runTest {
        repository.failure = java.io.IOException("offline")
        assertTrue(useCase.aroundPlayer(50.0, 19.0).isFailure)

        repository.failure = null
        repository.answer = listOf(place("Castle", 50.1))
        repository.failOn = setOf(2)
        assertEquals(1, useCase.aroundPlayer(50.0, 19.0).getOrThrow().size)
    }

    private class FakeNearby : NearbyRepository {
        var answer: List<NearbyPlace> = emptyList()
        var failure: Throwable? = null
        var failOn: Set<Int> = emptySet()
        var calls = 0

        override suspend fun around(
            latitude: Double,
            longitude: Double,
            radiusMeters: Int,
            language: AppLanguage,
        ): Result<List<NearbyPlace>> {
            calls++
            failure?.let { return Result.failure(it) }
            if (calls in failOn) return Result.failure(java.io.IOException("one bad request"))
            return Result.success(answer)
        }
    }
}
