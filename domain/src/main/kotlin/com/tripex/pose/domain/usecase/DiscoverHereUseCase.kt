package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.location.LocationTracker
import javax.inject.Inject

/**
 * "Just here" (E6): one fix, no tracking. The spot itself is always uncovered; standing in the
 * inner half of a town uncovers the whole town, with the same celebration as on a trip.
 *
 * No stop is required — the player pressed the button, which says "I am here" more clearly than
 * three minutes of standing still ever could.
 */
class DiscoverHereUseCase
    @Inject
    constructor(
        private val location: LocationTracker,
        private val unlockArea: UnlockAreaUseCase,
        private val autoUnlockCity: AutoUnlockCityUseCase,
        private val stampCountry: StampCountryUseCase,
    ) {
        sealed interface Result {
            val latitude: Double
            val longitude: Double

            data class City(val name: String, override val latitude: Double, override val longitude: Double) : Result

            /** Only the surroundings: outside any town, at its edge, or the town was already ours. */
            data class Area(override val latitude: Double, override val longitude: Double) : Result
        }

        /** Fails with [NoFixException] when no position arrives in time. */
        suspend operator fun invoke(): kotlin.Result<Result> = runCatching {
            val fix = location.preciseLocation() ?: throw NoFixException()
            unlockArea.single(fix.latitude, fix.longitude)
            // Being here is proof of presence, so this counts for the passport too.
            stampCountry(fix.latitude, fix.longitude)
            when (val city = autoUnlockCity(fix.latitude, fix.longitude)) {
                is AutoUnlockCityUseCase.Result.Unlocked -> Result.City(city.name, fix.latitude, fix.longitude)
                else -> Result.Area(fix.latitude, fix.longitude)
            }
        }

        class NoFixException : IllegalStateException("No position")
    }
