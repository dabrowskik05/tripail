package com.tripex.pose.ui.loading.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.tripex.pose.ui.theme.LocalCartoonStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Paper and ink for the screens that are not the map (E12): the start screen, the language
 * picker and the welcome. The same paper and ink the fog is drawn in; navy and gold by night.
 */
@Immutable
internal data class PaperPalette(
    val paper: Color,
    val ink: Color,
    val grain: Color,
    /** Laid over the window's map by night: discovered ground is only dimmed, never hidden. */
    val nightShade: Color,
)

private val DayPaper = PaperPalette(
    paper = Color(0xFFE9DDC2),
    ink = Color(0xFF4E3B26),
    grain = Color(0xFF4E3B26),
    nightShade = Color.Transparent,
)

private val NightPaper = PaperPalette(
    paper = Color(0xFF1C2038),
    ink = Color(0xFFFFD38A),
    grain = Color(0xFFFFFFFF),
    nightShade = Color(0x401C2038),
)

@Composable
internal fun paperPalette(): PaperPalette = if (LocalCartoonStyle.current.isNight) NightPaper else DayPaper

private const val GRAIN_DOTS = 1400
private const val GRAIN_ALPHA_MAX = 0.07f
private const val GRAIN_SEED = 7

/**
 * Flat paper with a fine, fixed grain. Fixed on purpose: grain that moved or scaled is what the
 * player rejected on the map (§3), and here nothing moves anyway.
 */
internal fun Modifier.paperBackground(palette: PaperPalette): Modifier = drawWithCache {
    val random = Random(GRAIN_SEED)
    val dots = List(GRAIN_DOTS) {
        Triple(
            Offset(random.nextFloat() * size.width, random.nextFloat() * size.height),
            random.nextFloat() * GRAIN_ALPHA_MAX,
            0.6f + random.nextFloat() * 0.9f,
        )
    }
    val unit = 1.dp.toPx()
    onDrawBehind {
        drawRect(palette.paper)
        for ((at, alpha, radius) in dots) {
            drawCircle(palette.grain.copy(alpha = alpha), radius = radius * unit, center = at)
        }
    }
}

// --- The window --------------------------------------------------------------------------------
// Shapes in the launcher icon's 108-unit viewport (app/res/drawable/ic_launcher_foreground.xml),
// so the icon and the start screen are the same picture.

private const val VIEWPORT_CENTER = 54f
private const val WINDOW_RADIUS = 27f
private const val EDGE_POINTS = 72
private const val INK_WIDTH_DP = 2f

private val Water = Color(0xFFBCE3F7)

/**
 * A coast, the corner of another land and two islands, in three continents' colours
 * (ContinentPalette). Asymmetric on purpose: three round spots read as a face.
 */
private val Land = listOf(
    Color(0xFF4A8B80) to "M20,44 L30,40 C34,38 37,41 41,40 C45,39 47,35 52,36 C55,37 54,42 58,44 " +
        "C62,46 60,51 56,53 C52,55 53,60 49,63 C46,66 47,71 43,74 C40,77 34,76 30,80 L20,88 Z",
    Color(0xFFE39B3B) to "M66,20 L88,20 L88,50 C84,52 80,49 77,51 C73,53 70,49 71,45 C72,41 67,40 66,36 " +
        "C65,32 69,30 68,26 Z",
    Color(0xFF8F75AD) to "M63,62 C66,60 70,61 70,64 C70,67 66,68 64,67 C62,66 61,64 63,62 Z " +
        "M72,70 C74,69 76,70 75,72 C74,74 72,73 72,70 Z",
)

/** The torn edge: a circle whose radius wavers by a few per cent, the same as the icon's. */
private fun tornEdge(radius: Float): Path = Path().apply {
    for (i in 0 until EDGE_POINTS) {
        val a = 2.0 * PI * i / EDGE_POINTS
        val wobble = 0.5 * sin(5 * a) + 0.35 * sin(11 * a + 1) + 0.3 * sin(23 * a + 2) + 0.25 * sin(37 * a + 3)
        val r = radius * (1f + (wobble / WINDOW_RADIUS).toFloat())
        val x = VIEWPORT_CENTER + r * cos(a).toFloat()
        val y = VIEWPORT_CENTER + r * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * A round window torn in the paper, with a coloured map underneath and ink along the torn edge.
 *
 * [reveal] is how far it is open, 0..1. The map stays put while the hole grows, so opening it
 * uncovers more of the same map — the fog lifting, which is what the app is about.
 */
@Composable
internal fun StartWindow(
    reveal: Float,
    palette: PaperPalette,
    modifier: Modifier = Modifier,
) {
    val land = remember { Land.map { (color, data) -> color to PathParser().parsePathString(data).toPath() } }
    Canvas(modifier = modifier) {
        val scale = size.minDimension / 2f / (WINDOW_RADIUS * 1.06f)
        val edge = tornEdge(WINDOW_RADIUS * reveal.coerceIn(0f, 1f))
        withTransform({
            translate(center.x - VIEWPORT_CENTER * scale, center.y - VIEWPORT_CENTER * scale)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            if (reveal <= 0f) return@withTransform
            clipPath(edge) {
                drawRect(Water, topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(108f, 108f))
                for ((color, path) in land) drawPath(path, color)
                drawRect(palette.nightShade, size = androidx.compose.ui.geometry.Size(108f, 108f))
            }
            drawPath(
                edge,
                palette.ink,
                style = Stroke(width = INK_WIDTH_DP.dp.toPx() / scale, join = StrokeJoin.Round),
            )
        }
    }
}
