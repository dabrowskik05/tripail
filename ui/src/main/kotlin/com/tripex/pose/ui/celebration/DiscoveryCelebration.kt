package com.tripex.pose.ui.celebration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.ui.continent.ContinentPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val NAME_FADE_MS = 500
private const val NAME_HOLD_MS = 1_500L
private const val BURST_MS = 1_200
private const val DROPS = 40
private const val NAME_HEIGHT_SHARE = 0.38f

private val InkDay = Color(0xFF4E3B26)
private val InkNight = Color(0xFFFFD38A)

/**
 * The reward for a discovery: the city's name, written large, and a quiet burst of ink drops in
 * the continents' colours where the city is.
 *
 * An overlay that takes no touches — the map underneath keeps working the whole time. The camera
 * is never moved for it: a city off screen gets the name only.
 *
 * @param project screen position (pixels, map coordinates) of a point, or `null` off screen.
 */
@Composable
internal fun DiscoveryCelebration(
    event: DiscoveryEvent,
    night: Boolean,
    project: (lat: Double, lng: Double) -> Offset?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val nameAlpha = remember(event) { Animatable(0f) }
    val burst = remember(event) { Animatable(0f) }
    val centre = remember(event) {
        (event as? DiscoveryEvent.CityDiscovered)?.let { project(it.lat, it.lng) }
    }
    val drops = remember(event) { dropsFor(event) }
    val name = when (event) {
        is DiscoveryEvent.CityDiscovered -> event.name
        is DiscoveryEvent.CountryEntered -> event.name
    }

    LaunchedEffect(event) {
        DiscoverySound.play(context)
        launch { burst.animateTo(1f, tween(BURST_MS, easing = LinearEasing)) }
        nameAlpha.animateTo(1f, tween(NAME_FADE_MS))
        delay(NAME_HOLD_MS)
        nameAlpha.animateTo(0f, tween(NAME_FADE_MS))
        onFinished()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (centre != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = burst.value
                if (t <= 0f || t >= 1f) return@Canvas
                val travel = 1f - (1f - t) * (1f - t) * (1f - t)
                val fade = 1f - t
                val maxReach = size.minDimension * 0.22f
                for (drop in drops) {
                    val reach = maxReach * drop.reach * travel
                    val at = Offset(
                        centre.x + cos(drop.angle) * reach,
                        centre.y + sin(drop.angle) * reach,
                    )
                    drawCircle(
                        color = drop.color.copy(alpha = 0.85f * fade),
                        radius = drop.size * (0.6f + 0.4f * fade) * density,
                        center = at,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = maxHeight * NAME_HEIGHT_SHARE)
                .padding(horizontal = 24.dp)
                .graphicsLayer { alpha = nameAlpha.value },
        ) {
            Text(
                text = name,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = 40.sp,
                    color = if (night) InkNight else InkDay,
                ),
            )
        }
    }
}

private class Drop(val angle: Float, val reach: Float, val size: Float, val color: Color)

/** The same city always bursts the same way; different cities differ. */
private fun dropsFor(event: DiscoveryEvent): List<Drop> {
    val random = Random(event.hashCode())
    val colors = ContinentId.entries
        .filter { it != ContinentId.Antarctica }
        .map { ContinentPalette.fill(it) }
    return List(DROPS) {
        Drop(
            angle = (random.nextFloat() * 2f * PI).toFloat(),
            reach = 0.35f + random.nextFloat() * 0.65f,
            size = 2.5f + random.nextFloat() * 4f,
            color = colors[random.nextInt(colors.size)],
        )
    }
}
