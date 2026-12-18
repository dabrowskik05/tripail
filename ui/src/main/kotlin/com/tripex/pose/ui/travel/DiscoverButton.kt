package com.tripex.pose.ui.travel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tripex.pose.ui.R
import com.tripex.pose.ui.theme.LocalCartoonStyle
import kotlinx.coroutines.delay

private const val MESSAGE_MS = 3_000L

/**
 * Everything the map offers about discovering where you are (E6): the hint card, a short message,
 * the one "Discover" button and its sheet.
 *
 * Permissions are asked for **here, at the moment of choosing**: location for both options,
 * notifications only for a trip. Nothing is asked when the app starts.
 *
 * @param showButton false while search is open or on the world level.
 */
@Composable
internal fun TravelControls(
    state: TravelViewModel.State,
    showButton: Boolean,
    onJustHere: () -> Unit,
    onStartTravel: () -> Unit,
    onStopTravel: () -> Unit,
    onDismissHint: () -> Unit,
    onMessageShown: () -> Unit,
    onOpenNearby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var sheetOpen by remember { mutableStateOf(false) }
    // The action waiting for a permission answer.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Refusing notifications does not stop a trip; it only keeps it quieter.
        pending?.invoke()
        pending = null
    }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            val next = pending
            pending = null
            next?.invoke()
        } else {
            pending = null
        }
    }

    fun withLocation(action: () -> Unit) {
        if (context.has(Manifest.permission.ACCESS_FINE_LOCATION)) {
            action()
        } else {
            pending = action
            location.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    fun startTrip() = withLocation {
        val needsNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !context.has(Manifest.permission.POST_NOTIFICATIONS)
        if (needsNotifications) {
            pending = onStartTravel
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartTravel()
        }
    }

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(MESSAGE_MS)
            onMessageShown()
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(visible = state.showTripHint && showButton, enter = fadeIn(), exit = fadeOut()) {
            TripHintCard(onAccept = { startTrip() }, onDismiss = onDismissHint)
        }
        AnimatedVisibility(visible = state.message != null && showButton, enter = fadeIn(), exit = fadeOut()) {
            MessagePill(
                text = when (state.message) {
                    TravelViewModel.Message.NoPosition -> stringResource(R.string.discover_no_position)
                    else -> stringResource(R.string.discover_area_done)
                },
            )
        }
        AnimatedVisibility(visible = showButton, enter = fadeIn(), exit = fadeOut()) {
            DiscoverButton(
                travelActive = state.travelActive,
                busy = state.busy,
                onClick = { sheetOpen = true },
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }

    if (sheetOpen) {
        DiscoverSheet(
            travelActive = state.travelActive,
            travelDays = state.travelDays,
            onJustHere = { withLocation(onJustHere) },
            onStartTravel = { startTrip() },
            onStopTravel = onStopTravel,
            // "Nearby" needs the player's position, so it asks for location like the other two.
            onNearby = { withLocation(onOpenNearby) },
            onDismiss = { sheetOpen = false },
        )
    }
}

/** A pill in the app's teal: "Discover", or "Trip on" with a dot while a trip runs. */
@Composable
internal fun DiscoverButton(
    travelActive: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = !busy,
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(containerColor = DiscoverTeal, contentColor = Color.White),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (travelActive) {
                Canvas(Modifier.size(10.dp)) { drawCircle(Color.White) }
            }
            Text(
                text = stringResource(
                    when {
                        busy -> R.string.discover_busy
                        travelActive -> R.string.discover_button_travel
                        else -> R.string.discover_button
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MessagePill(text: String) {
    val cartoon = LocalCartoonStyle.current
    Surface(shape = RoundedCornerShape(percent = 50), color = cartoon.paperBg, shadowElevation = 4.dp) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = cartoon.inkPrimary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

private fun Context.has(permission: String): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
