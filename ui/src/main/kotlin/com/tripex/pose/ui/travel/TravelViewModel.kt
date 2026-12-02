package com.tripex.pose.ui.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.location.TrackingController
import com.tripex.pose.domain.location.TrackingIntentRepository
import com.tripex.pose.domain.location.TravelWindow
import com.tripex.pose.domain.usecase.DiscoverHereUseCase
import com.tripex.pose.domain.usecase.SuggestTripUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The one "Discover" button and what hangs off it (E6): "Just here", the trip, the hint that a
 * trip may have started, and how long a trip lasts.
 *
 * Permissions are not asked for here — the screen asks, at the moment the player chooses, and
 * only calls in once they are granted.
 */
@HiltViewModel
class TravelViewModel @Inject constructor(
    private val trackingIntent: TrackingIntentRepository,
    private val controller: TrackingController,
    private val discoverHere: DiscoverHereUseCase,
    private val suggestTrip: SuggestTripUseCase,
) : ViewModel() {

    enum class Message { AreaDiscovered, NoPosition }

    data class State(
        val travelActive: Boolean = false,
        val busy: Boolean = false,
        val message: Message? = null,
        val showTripHint: Boolean = false,
        val travelDays: Int? = TravelWindow.DEFAULT_DAYS,
    )

    sealed interface Effect {
        /** The player asked where they are: show it (a deliberate action, so the camera moves). */
        data class ShowPosition(val latitude: Double, val longitude: Double) : Effect
    }

    private val local = MutableStateFlow(State())

    val state: StateFlow<State> = combine(
        local,
        trackingIntent.observe(),
        trackingIntent.observeTravelDays(),
    ) { base, active, days ->
        base.copy(travelActive = active, travelDays = days, showTripHint = base.showTripHint && !active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), State())

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    /** "Just here": location permission is already granted when this is called. */
    fun discoverHere() {
        if (local.value.busy) return
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            discoverHere.invoke()
                .onSuccess { result ->
                    // A town gets its celebration; plain surroundings get one quiet line.
                    val message = when (result) {
                        is DiscoverHereUseCase.Result.City -> null
                        is DiscoverHereUseCase.Result.Area -> Message.AreaDiscovered
                    }
                    local.update { it.copy(busy = false, message = message) }
                    _effects.send(Effect.ShowPosition(result.latitude, result.longitude))
                }
                .onFailure { local.update { it.copy(busy = false, message = Message.NoPosition) } }
        }
    }

    /** The whole trip. Location (and, where needed, notifications) are already settled. */
    fun startTravel() {
        local.update { it.copy(showTripHint = false) }
        viewModelScope.launch {
            val days = trackingIntent.observeTravelDays().first()
            trackingIntent.setTravelUntil(TravelWindow.untilFrom(System.currentTimeMillis(), days))
            controller.startTracking()
        }
    }

    fun stopTravel() = controller.stopTracking()

    fun clearMessage() = local.update { it.copy(message = null) }

    /** Called when the map comes up and location is allowed. */
    fun checkTripHint() {
        viewModelScope.launch {
            if (runCatching { suggestTrip() }.getOrDefault(false)) {
                local.update { it.copy(showTripHint = true) }
            }
        }
    }

    fun dismissTripHint() = local.update { it.copy(showTripHint = false) }

    fun setTravelDays(days: Int?) {
        viewModelScope.launch { trackingIntent.setTravelDays(days) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
