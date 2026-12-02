package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.H3Converter
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.location.LocationTracker
import com.tripex.pose.domain.location.TrackingIntentRepository
import com.tripex.pose.domain.repository.UnlockedAreaRepository
import javax.inject.Inject

/**
 * "Looks like a trip — switch it on?" (E6, variant a).
 *
 * Without tracking in the background a departure cannot be noticed as it happens; it can be
 * noticed the next time the app is opened far from home. "Home" is simply where most of the trail
 * is. At most once a day, never while a trip is already on, never without a trail to compare to.
 */
class SuggestTripUseCase
    @Inject
    constructor(
        private val location: LocationTracker,
        private val trail: UnlockedAreaRepository,
        private val h3: H3Converter,
        private val intent: TrackingIntentRepository,
    ) {
        suspend operator fun invoke(nowMs: Long = System.currentTimeMillis()): Boolean {
            if (intent.isRequested()) return false
            if (nowMs - intent.tripHintShownAt() < HINT_INTERVAL_MS) return false
            val home = trail.homeCell() ?: return false
            val here = location.currentLocation() ?: return false
            val (homeLat, homeLng) = runCatching { h3.cellCenter(home) }.getOrNull() ?: return false
            val far = TrailCorridor.distanceMeters(homeLat, homeLng, here.latitude, here.longitude) > AWAY_M
            if (far) intent.setTripHintShownAt(nowMs)
            return far
        }

        companion object {
            const val AWAY_M = 100_000.0
            const val HINT_INTERVAL_MS = 24L * 60 * 60 * 1000
        }
    }
