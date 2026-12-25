package com.tripex.pose.ui.loading

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tripex.pose.ui.R
import com.tripex.pose.ui.components.ChunkyButton
import com.tripex.pose.ui.loading.components.StartWindow
import com.tripex.pose.ui.loading.components.paperBackground
import com.tripex.pose.ui.loading.components.paperPalette
import com.tripex.pose.ui.theme.TripailTheme

/**
 * First launch only, right after the language (E12, "the first minute"): what the app is, in two
 * sentences, and that nothing leaves the phone. No permission is asked here — each one is asked
 * when it is first needed.
 */
@Composable
fun WelcomeScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = paperPalette()
    Box(
        modifier = modifier
            .fillMaxSize()
            .paperBackground(palette),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StartWindow(reveal = 1f, palette = palette, modifier = Modifier.size(160.dp))
            Spacer(Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif),
                color = palette.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.welcome_privacy),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(40.dp))
            ChunkyButton(
                text = stringResource(R.string.welcome_start),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    TripailTheme { WelcomeScreen(onStart = {}) }
}
