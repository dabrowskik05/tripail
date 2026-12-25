package com.tripex.pose.ui.loading

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tripex.pose.ui.R
import com.tripex.pose.ui.loading.components.PaperPalette
import com.tripex.pose.ui.loading.components.StartWindow
import com.tripex.pose.ui.loading.components.TripailLogo
import com.tripex.pose.ui.loading.components.paperBackground
import com.tripex.pose.ui.loading.components.paperPalette
import com.tripex.pose.ui.shell.AppShellContract
import com.tripex.pose.ui.shell.AppShellContract.FailedSignal
import com.tripex.pose.ui.shell.AppShellContract.Readiness
import com.tripex.pose.ui.theme.TripailTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Never shorter than this, so a hot start does not flash the screen past (E12). */
private const val MIN_SHOWN_MILLIS = 800L

/** The words appear only if preparing takes noticeably long; a quick start is just the picture. */
private const val WORDS_AFTER_MILLIS = 1_500L

/** How open the window is before anything is ready, and how fast it follows the real progress. */
private const val REVEAL_START = 0.3f
private const val REVEAL_MILLIS = 700

private val WindowSize = 200.dp

/**
 * The start screen (E12): paper, the name in ink, and a window torn in the paper that opens as the
 * app gets ready.
 *
 * The window is the progress indicator, and it follows **real** startup steps (the state's
 * `progress`), not a timer. There is no "Enter" button: once everything is ready, and the screen
 * has been up for at least [MIN_SHOWN_MILLIS], it leaves by itself ([onReady]). A blocking failure
 * stops it with one sentence and "Try again".
 */
@Composable
fun TripLoadingScreen(
    state: AppShellContract.State,
    onReady: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = paperPalette()
    val shownAt = remember { SystemClock.uptimeMillis() }
    val currentOnReady by rememberUpdatedState(onReady)
    val failed = state.readiness as? Readiness.Failed
    val blocked = failed != null && !failed.degraded

    val target = if (state.canEnter) 1f else REVEAL_START + (1f - REVEAL_START) * state.progress
    val reveal by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(REVEAL_MILLIS, easing = FastOutSlowInEasing),
        label = "start-window",
    )

    var wordsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(WORDS_AFTER_MILLIS)
        wordsVisible = true
    }

    LaunchedEffect(state.canLeave) {
        if (!state.canLeave) return@LaunchedEffect
        val left = MIN_SHOWN_MILLIS - (SystemClock.uptimeMillis() - shownAt)
        if (left > 0) delay(left)
        // The window finishes opening before the screen goes: the open window *is* "ready".
        snapshotFlow { reveal }.first { it >= 0.995f }
        currentOnReady()
    }

    StartScreenLayout(
        palette = palette,
        reveal = reveal,
        modifier = modifier,
    ) {
        when {
            blocked -> FailureNotice(palette, onRetry)
            else -> AnimatedVisibility(
                visible = wordsVisible && !state.canEnter,
                enter = fadeIn(tween(400)),
                exit = fadeOut(tween(200)),
            ) {
                Text(
                    text = stringResource(R.string.loading_preparing),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.ink.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Name, window, and one line underneath. Shared with nothing else on purpose: the welcome screen
 * has its own, calmer arrangement.
 */
@Composable
private fun StartScreenLayout(
    palette: PaperPalette,
    reveal: Float,
    modifier: Modifier = Modifier,
    bottom: @Composable () -> Unit,
) {
    val description = stringResource(R.string.logo_content_description)
    Box(
        modifier = modifier
            .fillMaxSize()
            .paperBackground(palette)
            .semantics { contentDescription = description },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TripailLogo(palette = palette)
            Spacer(Modifier.height(32.dp))
            StartWindow(reveal = reveal, palette = palette, modifier = Modifier.size(WindowSize))
            Spacer(Modifier.height(32.dp))
            // Reserved, so the picture does not jump when a line appears under it.
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                contentAlignment = Alignment.TopCenter,
            ) { bottom() }
        }
    }
}

@Composable
private fun FailureNotice(
    palette: PaperPalette,
    onRetry: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.loading_failed),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.ink,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                text = stringResource(R.string.loading_retry),
                style = MaterialTheme.typography.labelLarge,
                color = palette.ink,
            )
        }
    }
}

@Preview(name = "Start — preparing")
@Composable
private fun TripLoadingScreenPreparingPreview() {
    TripailTheme {
        TripLoadingScreen(
            state = AppShellContract.State(progress = 0.4f),
            onReady = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Start — ready")
@Composable
private fun TripLoadingScreenReadyPreview() {
    TripailTheme {
        TripLoadingScreen(
            state = AppShellContract.State(readiness = Readiness.Ready, progress = 1f),
            onReady = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Start — failed")
@Composable
private fun TripLoadingScreenFailedPreview() {
    TripailTheme {
        TripLoadingScreen(
            state = AppShellContract.State(
                readiness = Readiness.Failed(FailedSignal.Hexes, degraded = false),
                progress = 0.8f,
            ),
            onReady = {},
            onRetry = {},
        )
    }
}
