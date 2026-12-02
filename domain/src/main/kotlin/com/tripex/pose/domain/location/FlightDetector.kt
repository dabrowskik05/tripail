package com.tripex.pose.domain.location

import com.tripex.pose.domain.geo.TrailCorridor

/**
 * Tells a flight from a drive (E6): a long jump at airliner speed between two fixes.
 *
 * A flight is drawn as a dashed arc, never as a corridor — nobody discovered the clouds.
 */
object FlightDetector {

    const val MIN_DISTANCE_M = 300_000.0
    const val MIN_SPEED_KMH = 150.0
    const val MAX_SPEED_KMH = 1_200.0

    /** Older than this, the previous fix says nothing about how the player got here. */
    const val MAX_GAP_MS = 24L * 60 * 60 * 1000

    /**
     * @param anySpeed debug builds only: a test can teleport the emulator, which is far faster
     *   than any plane.
     */
    fun isFlight(
        from: TrackingSession.Fix,
        toLat: Double,
        toLng: Double,
        nowMs: Long,
        anySpeed: Boolean = false,
    ): Boolean {
        val gapMs = nowMs - from.atMs
        if (gapMs <= 0 || gapMs > MAX_GAP_MS) return false
        val distance = TrailCorridor.distanceMeters(from.latitude, from.longitude, toLat, toLng)
        if (distance <= MIN_DISTANCE_M) return false
        val kmh = distance / 1_000.0 / (gapMs / 3_600_000.0)
        if (kmh < MIN_SPEED_KMH) return false
        return anySpeed || kmh <= MAX_SPEED_KMH
    }
}
