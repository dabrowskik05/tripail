package com.tripex.pose.domain.location

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlightDetectorTest {

    private val hour = 60L * 60 * 1000
    private val warsaw = TrackingSession.Fix(52.23, 21.01, atMs = 0L)

    /** Degrees of latitude for a given distance straight north. */
    private fun northKm(km: Double) = warsaw.latitude + km / 111.32

    @Test
    fun `299 km is not a flight`() {
        assertFalse(FlightDetector.isFlight(warsaw, northKm(299.0), warsaw.longitude, nowMs = hour))
    }

    @Test
    fun `800 km in two hours is a flight`() {
        assertTrue(FlightDetector.isFlight(warsaw, northKm(800.0), warsaw.longitude, nowMs = 2 * hour))
    }

    @Test
    fun `800 km in twenty hours is a long drive`() {
        assertFalse(FlightDetector.isFlight(warsaw, northKm(800.0), warsaw.longitude, nowMs = 20 * hour))
    }

    @Test
    fun `a teleport is too fast for a plane unless testing`() {
        val rome = 41.80 to 12.25
        assertFalse(FlightDetector.isFlight(warsaw, rome.first, rome.second, nowMs = 60_000))
        assertTrue(FlightDetector.isFlight(warsaw, rome.first, rome.second, nowMs = 60_000, anySpeed = true))
    }
}
