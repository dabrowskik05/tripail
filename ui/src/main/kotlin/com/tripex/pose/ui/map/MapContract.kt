package com.tripex.pose.ui.map

import com.tripex.pose.domain.location.TrackingState

/**
 * The explore level: tracking status and permissions.
 *
 * Search used to live here too. It now belongs to `SearchViewModel`, above the navigation graph,
 * because the magnifier is in the top bar on every level and a search result behaves the same
 * wherever it was typed (V3.2.2).
 */
object MapContract {

    sealed interface StatusMessage {
        data object PreciseLocationRequired : StatusMessage
        data object PermissionMissing : StatusMessage
        data object LocationDisabled : StatusMessage
        data object TrackingActive : StatusMessage
    }

    data class State(
        val trackingState: TrackingState = TrackingState.Idle,
        val hasFineLocation: Boolean = false,
        val needsPreciseLocationHint: Boolean = false,
        val statusMessage: StatusMessage? = null,
    )

    sealed interface Intent {
        /** Reported only; a trip is switched on with the "Discover" button (E6). */
        data class PermissionsUpdated(
            val fineGranted: Boolean,
            val coarseOnly: Boolean,
        ) : Intent

        data object OpenSettingsRequested : Intent
    }

    sealed interface Effect {
        data object RequestLocationPermissions : Effect
        data object RequestNotificationPermission : Effect
        data object OpenAppSettings : Effect
    }
}
