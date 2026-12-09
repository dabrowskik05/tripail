package com.tripex.pose.domain.geo

import com.tripex.pose.domain.geo.CoverageResolutionPolicy.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverageResolutionPolicyTest {

    @Test
    fun `ordinary countries are measured in areas of about 250 km2`() {
        // Poland ~312 000 km², Czechia ~79 000, Slovenia ~20 000 (80 cells) — all resolution 5.
        for (area in listOf(312_000.0, 79_000.0, 20_000.0, 9_985_000.0)) {
            assertEquals("area $area", CoverageResolutionPolicy.RESOLUTION_AREA, resolutionFor(Kind.Country, area))
        }
    }

    @Test
    fun `a country with fewer than forty areas is measured finer`() {
        // Luxembourg ~2 600 km² would be ~10 cells at resolution 5; Malta ~316 km² even fewer.
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Country, 2_600.0))
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Country, 316.0))
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Country, 10_000.0))
    }

    @Test
    fun `regions are always measured finer`() {
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Region, 35_500.0))
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Region, 200.0))
    }

    @Test
    fun `continents keep their coarse resolution`() {
        assertEquals(CoverageResolutionPolicy.RESOLUTION_CONTINENT, resolutionFor(Kind.Continent, 44_000_000.0))
    }

    @Test
    fun `a huge area steps coarser instead of blowing the denominator`() {
        // Russia at resolution 5 would be ~68 000 cells.
        val russia = resolutionFor(Kind.Country, 17_100_000.0)
        assertEquals(CoverageResolutionPolicy.RESOLUTION_CONTINENT, russia)
        // A 3 million km² region at resolution 6 would be ~83 000 cells.
        assertEquals(CoverageResolutionPolicy.RESOLUTION_AREA, resolutionFor(Kind.Region, 3_100_000.0))
    }

    @Test
    fun `no area ever needs more cells than the ceiling`() {
        val areas = generateSequence(500.0) { it * 1.5 }.takeWhile { it < 50_000_000.0 }.toList()
        for (kind in Kind.entries) {
            for (area in areas) {
                val resolution = resolutionFor(kind, area)
                val cells = area / CoverageResolutionPolicy.cellAreaKm2(resolution)
                assertTrue("$kind $area km² → $cells cells", cells <= CoverageResolutionPolicy.MAX_DENOMINATOR_CELLS)
            }
        }
    }

    @Test
    fun `degenerate areas still yield a usable resolution`() {
        assertEquals(CoverageResolutionPolicy.RESOLUTION_FINE, resolutionFor(Kind.Country, 0.0))
    }

    @Test
    fun `refining stops at the trail resolution`() {
        assertEquals(7, CoverageResolutionPolicy.refined(6))
        assertEquals(H3Config.TRAIL_RESOLUTION, CoverageResolutionPolicy.refined(8))
        assertNull(CoverageResolutionPolicy.refined(H3Config.TRAIL_RESOLUTION))
    }

    private fun resolutionFor(kind: Kind, area: Double) = CoverageResolutionPolicy.resolutionFor(kind, area)
}
