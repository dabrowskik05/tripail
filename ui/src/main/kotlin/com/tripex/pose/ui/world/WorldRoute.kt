package com.tripex.pose.ui.world

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.ui.R
import com.tripex.pose.ui.explore.BoundaryMapScreen
import com.tripex.pose.ui.explore.components.PanelHint
import com.tripex.pose.ui.map.host.MapHostState
import com.tripex.pose.ui.map.host.MapLevel
import com.tripex.pose.ui.map.host.MapScene
import com.tripex.pose.ui.shell.chrome.AppChromeState

/** Europe and Africa in the middle, the Americas and Asia at the edges, as on a wall map. */
private val WORLD_VIEW = GeoBounds(north = 72.0, south = -40.0, east = 60.0, west = -30.0)

/**
 * The top floor (E7): the same one map, painted as seven coloured continents on a plain sea.
 *
 * One tap on a continent goes straight in — no "Select" button, no slider; dragging sideways
 * still turns the world. Back from here leaves the app.
 */
@Composable
fun WorldRoute(
    host: MapHostState,
    chrome: AppChromeState,
    onOpenContinent: (ContinentId) -> Unit,
    onExit: () -> Unit,
) {
    // Placed without a flight the first time, flown back to when returning from a continent.
    var entered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        host.limitTo(null)
        host.flyTo(WORLD_VIEW, animate = entered, fill = true)
        entered = true
    }

    BoundaryMapScreen(
        host = host,
        chrome = chrome,
        scene = MapScene(level = MapLevel.World),
        title = stringResource(R.string.continent_world_title),
        onBack = onExit,
        onTap = { tap ->
            tap.continentId
                ?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }
                ?.let(onOpenContinent)
        },
        panel = Unit,
        panelKey = { it },
    ) {
        PanelHint(
            text = stringResource(R.string.continent_hint),
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        )
    }
}
