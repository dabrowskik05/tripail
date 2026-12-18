package com.tripex.pose.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.settings.AppSettingsRepository
import com.tripex.pose.domain.settings.NightMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Sound, vibration and night mode (E10) — read by the whole app, written by the settings. */
@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    private val repository: AppSettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettingsRepository.Settings> = repository.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettingsRepository.Settings())

    fun setSound(on: Boolean) {
        viewModelScope.launch { repository.setSound(on) }
    }

    fun setVibration(on: Boolean) {
        viewModelScope.launch { repository.setVibration(on) }
    }

    fun setNightMode(mode: NightMode) {
        viewModelScope.launch { repository.setNightMode(mode) }
    }
}
