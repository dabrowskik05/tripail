package com.tripex.pose

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.tripex.pose.domain.location.TrackingController
import com.tripex.pose.domain.location.TrackingIntentRepository
import com.tripex.pose.ui.TripailApp
import com.tripex.pose.ui.theme.TripailTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var trackingController: TrackingController
    @Inject lateinit var trackingIntent: TrackingIntentRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TripailTheme {
                TripailApp()
            }
        }
    }

    /**
     * Nothing is asked for and nothing starts on its own (E6): a trip is switched on with the
     * "Discover" button, and permissions are asked for at that moment.
     *
     * The one thing done here is resuming a trip that is still on — the system may have stopped
     * it while the app was closed, and with the app on screen it is allowed to run again.
     */
    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            if (!trackingIntent.isRequested()) return@launch
            // Over, or left behind by the old always-on tracking: switch it off for good.
            if (!trackingIntent.isTripActive(System.currentTimeMillis())) {
                trackingController.stopTracking()
            } else if (hasFineLocation()) {
                trackingController.startTracking()
            }
        }
    }

    private fun hasFineLocation(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
}
