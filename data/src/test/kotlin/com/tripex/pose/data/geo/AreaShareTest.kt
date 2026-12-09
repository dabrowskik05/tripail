package com.tripex.pose.data.geo

import com.tripex.pose.domain.geo.CoverageResolutionPolicy
import com.tripex.pose.domain.geo.CoverageResolutionPolicy.Kind
import com.tripex.pose.domain.geo.H3Config
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.geo.atlas.Ring
import com.tripex.pose.domain.geo.projection.GeometryOps
import com.uber.h3core.H3Core
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The plan's sanity check for the "areas" share (E8): a believable trip across Poland — Kraków to
 * Gdańsk and Wrocław to Lublin, ~870 km in total — must move the bar visibly. If the share came
 * out under 5% the resolution would have to go coarser for the big countries.
 *
 * Poland here is a coarse outline (a few dozen vertices), good to a few percent; real borders are
 * only needed for the real app.
 */
class AreaShareTest {

    private lateinit var utils: H3Utils

    @Before
    fun setUp() {
        utils = H3Utils(H3Core.newInstance())
    }

    @Test
    fun `a country is measured in areas of about 250 km2`() {
        val resolution = CoverageResolutionPolicy.resolutionFor(Kind.Country, GeometryOps.areaKm2(listOf(POLAND)))
        assertEquals(5, resolution)

        val cells = utils.cellsForPolygon(listOf(POLAND), resolution)

        // ~312 000 km² / ~253 km² ≈ 1 240; the outline is coarse, so allow a generous band.
        assertTrue("cells=${cells.size}", cells.size in 1_000..1_500)
    }

    @Test
    fun `two long drives across Poland are worth at least five percent`() {
        val resolution = CoverageResolutionPolicy.RESOLUTION_AREA
        val area = utils.cellsForPolygon(listOf(POLAND), resolution)

        val trail = HashSet<Long>()
        for ((from, to) in listOf(KRAKOW to GDANSK, WROCLAW to LUBLIN)) {
            for ((lat, lng) in along(from, to)) {
                val cell = utils.parentOf(utils.cellAt(lat, lng), H3Config.TRAIL_RESOLUTION)
                trail += utils.parentOf(cell, resolution)
            }
        }
        val discovered = trail.count { it in area }
        val share = discovered * 100.0 / area.size

        println("synthetic trail: $discovered of ${area.size} areas = ${"%.1f".format(share)}%")
        assertTrue("share=$share%", share >= 5.0)
    }

    /** Points every ~150 m on the straight line — enough that no cell on the way is skipped. */
    private fun along(from: Pair<Double, Double>, to: Pair<Double, Double>): List<Pair<Double, Double>> {
        val km = TrailCorridor.distanceMeters(from.first, from.second, to.first, to.second) / METERS_PER_KM
        val steps = max(1, (km / STEP_KM).toInt())
        return List(steps + 1) { i ->
            val t = i.toDouble() / steps
            (from.first + (to.first - from.first) * t) to (from.second + (to.second - from.second) * t)
        }
    }

    private companion object {
        const val STEP_KM = 0.15
        const val METERS_PER_KM = 1_000.0
        val KRAKOW = 50.0647 to 19.9450
        val GDANSK = 54.3520 to 18.6466
        val WROCLAW = 51.1079 to 17.0385
        val LUBLIN = 51.2465 to 22.5684

        /** Longitude, latitude; clockwise from the north-west corner of the coast. */
        val POLAND: Ring = listOf(
            14.12 to 53.93, 15.55 to 54.20, 16.60 to 54.45, 17.55 to 54.76, 18.55 to 54.75,
            18.95 to 54.45, 19.40 to 54.35, 19.80 to 54.43, 22.80 to 54.36, 23.50 to 54.05,
            23.50 to 53.60, 23.95 to 52.70, 23.60 to 51.75, 24.10 to 50.85, 23.50 to 50.40,
            22.65 to 49.55, 22.50 to 49.05, 21.05 to 49.40, 19.80 to 49.20, 18.90 to 49.50,
            18.00 to 50.00, 16.90 to 50.40, 16.20 to 50.40, 15.00 to 51.00, 14.82 to 50.87,
            14.60 to 51.80, 14.70 to 52.50, 14.12 to 52.85, 14.12 to 53.93,
        )
    }
}
