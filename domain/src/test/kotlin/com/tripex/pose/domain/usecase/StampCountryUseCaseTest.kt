package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryFeature
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.repository.CountryStamp
import com.tripex.pose.domain.repository.CountryStampRepository
import com.tripex.pose.domain.settings.AppLanguage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StampCountryUseCaseTest {

    private val poland = feature("PL", "Poland", "Polska")
    private val czechia = feature("CZ", "Czechia", "Czechy")

    /** Everything at longitude below 18.63 is Poland, the rest Czechia. */
    private val bundle = CountingBundle { _, lng -> if (lng < BORDER_LNG) poland else czechia }
    private val stamps = FakeStamps()
    private val events = DiscoveryEvents()

    private fun useCase(source: BoundaryGeometrySource = bundle) = StampCountryUseCase(
        boundaries = source,
        stamps = stamps,
        h3 = FakeGridH3(),
        events = events,
        language = FakeAppLanguageRepository(AppLanguage.Polish),
    )

    @Test
    fun `a new country is stamped once and announced once`() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<DiscoveryEvent>()
        val job = launch { events.events.collect { seen += it } }
        val useCase = useCase()

        assertEquals("PL", useCase(50.0, 18.0, atMs = 10L))
        // A different spot in the same country: checked, but nothing new.
        assertNull(useCase(50.0, 18.1, atMs = 20L))

        job.cancel()
        assertEquals(listOf(CountryStamp("PL", 10L)), stamps.all.value)
        assertEquals(1, seen.size)
        val event = seen.single() as DiscoveryEvent.CountryEntered
        assertEquals("PL", event.iso2)
        assertEquals("Polska", event.name)
    }

    @Test
    fun `the same cell is not looked up again`() = runTest(UnconfinedTestDispatcher()) {
        val useCase = useCase()

        useCase(50.0, 18.0)
        useCase(50.0, 18.0)
        useCase(50.0001, 18.0001) // still the same 0.001° cell

        assertEquals(1, bundle.lookups)
    }

    @Test
    fun `crossing the border adds the second country`() = runTest(UnconfinedTestDispatcher()) {
        val useCase = useCase()

        assertEquals("PL", useCase(50.0, 18.6, atMs = 1L))
        assertEquals("CZ", useCase(50.0, 18.7, atMs = 2L))

        assertEquals(listOf("PL", "CZ"), stamps.all.value.map { it.iso2 })
    }

    @Test
    fun `coming back to a country already stamped does nothing`() = runTest(UnconfinedTestDispatcher()) {
        val useCase = useCase()

        useCase(50.0, 18.6, atMs = 1L)
        useCase(50.0, 18.7, atMs = 2L)
        assertNull(useCase(50.0, 18.6, atMs = 3L))

        assertEquals(2, stamps.all.value.size)
        assertEquals(1L, stamps.all.value.first { it.iso2 == "PL" }.firstAt)
    }

    @Test
    fun `an import stamps quietly`() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<DiscoveryEvent>()
        val job = launch { events.events.collect { seen += it } }

        assertEquals("CZ", useCase()(50.0, 18.9, atMs = 5L, announce = false))

        job.cancel()
        assertTrue(seen.isEmpty())
        assertEquals(1, stamps.all.value.size)
    }

    @Test
    fun `at sea nothing is stamped and the next fix looks again`() = runTest(UnconfinedTestDispatcher()) {
        val sea = CountingBundle { _, _ -> null }
        val useCase = useCase(sea)

        assertNull(useCase(55.0, 18.0))
        assertNull(useCase(55.0, 18.0))

        assertEquals(2, sea.lookups)
        assertTrue(stamps.all.value.isEmpty())
    }

    private fun feature(iso2: String, name: String, namePl: String) = BoundaryFeature(
        level = AdminLevel.Adm0,
        id = iso2,
        name = name,
        namePl = namePl,
        countryIso2 = null,
        continentId = "Europe",
    )

    private class CountingBundle(
        private val answer: (lat: Double, lng: Double) -> BoundaryFeature?,
    ) : BoundaryGeometrySource {
        var lookups = 0
            private set

        override suspend fun rings(level: AdminLevel, id: String): Result<List<Ring>> =
            Result.failure(IllegalStateException())

        override suspend fun feature(level: AdminLevel, id: String): BoundaryFeature? = null

        override suspend fun featureAt(level: AdminLevel, lat: Double, lng: Double): BoundaryFeature? {
            lookups++
            return answer(lat, lng)
        }
    }

    private companion object {
        const val BORDER_LNG = 18.65
    }
}

/** In-memory passport. */
internal class FakeStamps : CountryStampRepository {
    val all = MutableStateFlow<List<CountryStamp>>(emptyList())

    override suspend fun add(iso2: String, atMs: Long): Boolean {
        if (all.value.any { it.iso2 == iso2 }) return false
        all.value = all.value + CountryStamp(iso2, atMs)
        return true
    }

    override fun observeAll(): Flow<List<CountryStamp>> = all.map { rows -> rows.sortedBy { it.firstAt } }
}
