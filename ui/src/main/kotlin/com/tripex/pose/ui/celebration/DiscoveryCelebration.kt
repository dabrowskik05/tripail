package com.tripex.pose.ui.celebration

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.tripex.pose.ui.explore.AreaLabels
import com.tripex.pose.ui.explore.CountryFlag
import com.tripex.pose.ui.passport.StampCanvas
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

private const val STAMP_ARRIVE_MS = 400
private const val STAMP_HOLD_MS = 1_200L
private const val STAMP_FADE_MS = 400
private const val STAMP_START_SCALE = 1.4f
private const val STAMP_START_TURN = -10f
private val StampSize = 220.dp

private val InkDay = Color(0xFF4E3B26)
private val InkNight = Color(0xFFFFD38A)
private val PaperSheet = Color(0xFFE9DDC2)

/**
 * The reward for a discovery. A city: its name, written large, and a quiet burst of ink drops in
 * the continents' colours where the city is. A country: its passport stamp, which lands on the
 * map a little larger than life and settles.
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
    when (event) {
        is DiscoveryEvent.CityDiscovered -> CityCelebration(event, night, project, onFinished, modifier)
        is DiscoveryEvent.CountryEntered -> StampCelebration(event, onFinished, modifier)
    }
}

@Composable
private fun CityCelebration(
    event: DiscoveryEvent.CityDiscovered,
    night: Boolean,
    project: (lat: Double, lng: Double) -> Offset?,
    onFinished: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val nameAlpha = remember(event) { Animatable(0f) }
    val burst = remember(event) { Animatable(0f) }
    val centre = remember(event) { project(event.lat, event.lng) }
    val drops = remember(event) { dropsFor(event) }

    LaunchedEffect(event) {
        DiscoverySound.play(context)
        Haptics.tick(context)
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
                text = event.name,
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

/**
 * The passport stamp arriving (E8): scale 1.4 → 1 with a slight turn in 0.4 s, held for 1.2 s,
 * then gone. It sits on a sheet of paper, because ink straight on the map would not be legible.
 */
@Composable
private fun StampCelebration(
    event: DiscoveryEvent.CountryEntered,
    onFinished: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val scale = remember(event) { Animatable(STAMP_START_SCALE) }
    val turn = remember(event) { Animatable(STAMP_START_TURN) }
    val alpha = remember(event) { Animatable(0f) }
    val continent = remember(event) {
        event.continentId?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }
    }

    LaunchedEffect(event) {
        DiscoverySound.play(context)
        Haptics.tick(context)
        launch { scale.animateTo(1f, tween(STAMP_ARRIVE_MS, easing = FastOutSlowInEasing)) }
        launch { turn.animateTo(0f, tween(STAMP_ARRIVE_MS, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(STAMP_ARRIVE_MS))
        delay(STAMP_HOLD_MS)
        alpha.animateTo(0f, tween(STAMP_FADE_MS))
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(StampSize)
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(PaperSheet.copy(alpha = 0.94f))
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            StampCanvas(
                iso2 = event.iso2,
                name = AreaLabels.country(event.iso2, event.name),
                flag = CountryFlag.of(event.iso2),
                date = stampDate(event.atMs),
                ink = stampInk(continent),
                extraRotation = turn.value,
            )
        }
    }
}

/** "03.2026" — month and year of the first visit, the same in every language. */
internal fun stampDate(atMs: Long): String =
    SimpleDateFormat("MM.yyyy", Locale.ROOT).format(Date(atMs))

/** The continent's colour, darkened so it holds on paper; plain ink where the continent is unknown. */
internal fun stampInk(continent: ContinentId?): Color =
    if (continent == null || continent == ContinentId.Antarctica) InkDay else ContinentPalette.mapTints(continent).border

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
