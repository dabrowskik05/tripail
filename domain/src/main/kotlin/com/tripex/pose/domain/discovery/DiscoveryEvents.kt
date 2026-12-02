package com.tripex.pose.domain.discovery

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Something worth celebrating, raised the moment it happens (E5). */
sealed interface DiscoveryEvent {
    data class CityDiscovered(
        val name: String,
        val lat: Double,
        val lng: Double,
        val radiusMeters: Double,
    ) : DiscoveryEvent

    data class CountryEntered(val iso2: String, val name: String) : DiscoveryEvent
}

/**
 * The bridge from whoever discovers something (the tracking service, a button) to the screen.
 *
 * No replay on purpose: with the app in the background nobody is watching, and a celebration
 * fired an hour later for a city long left behind would be noise. The travel notification
 * carries the count instead.
 */
@Singleton
class DiscoveryEvents @Inject constructor() {
    private val flow = MutableSharedFlow<DiscoveryEvent>(extraBufferCapacity = BUFFER)

    val events: SharedFlow<DiscoveryEvent> = flow.asSharedFlow()

    /** Never suspends: without a collector the event is simply dropped. */
    fun emit(event: DiscoveryEvent) {
        flow.tryEmit(event)
    }

    private companion object {
        const val BUFFER = 8
    }
}
