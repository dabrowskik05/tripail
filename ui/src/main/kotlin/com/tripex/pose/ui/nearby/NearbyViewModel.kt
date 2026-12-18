package com.tripex.pose.ui.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.location.LocationTracker
import com.tripex.pose.domain.usecase.NearbyItem
import com.tripex.pose.domain.usecase.ObserveNearbyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the "Nearby" sheet is about: where the player stands, or a town they discovered. */
sealed interface NearbyRequest {
    data object Player : NearbyRequest

    data class Town(val name: String, val latitude: Double, val longitude: Double) : NearbyRequest
}

@HiltViewModel
class NearbyViewModel @Inject constructor(
    private val nearby: ObserveNearbyUseCase,
    private val location: LocationTracker,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Loaded(val items: List<NearbyItem>) : UiState
        data object Offline : UiState
        data object NoPosition : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var job: Job? = null

    fun load(request: NearbyRequest) {
        job?.cancel()
        _state.value = UiState.Loading
        job = viewModelScope.launch {
            val result = when (request) {
                NearbyRequest.Player -> {
                    val fix = location.currentLocation()
                    if (fix == null) {
                        _state.value = UiState.NoPosition
                        return@launch
                    }
                    nearby.aroundPlayer(fix.latitude, fix.longitude)
                }

                is NearbyRequest.Town -> nearby.aroundTown(request.latitude, request.longitude)
            }
            _state.value = result.fold(
                onSuccess = { UiState.Loaded(it) },
                onFailure = { UiState.Offline },
            )
        }
    }
}
