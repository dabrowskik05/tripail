package com.tripex.pose.ui.passport

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The three shapes a stamp can take. Which one a country gets never changes. */
internal enum class StampShape { Circle, RoundedRectangle, Octagon }

/**
 * A passport stamp: double outline in the continent's colour, the country's name in capitals and
 * the month of the first visit.
 *
 * Everything is derived from the country code, so a country looks the same every time it is
 * drawn: the shape from `hash % 3`, the tilt from the same hash, within ±6°. Drawn at 85% opacity
 * so the paper shows through, the way ink does. No image is loaded from anywhere; the flag is the
 * small emoji in the corner.
 *
 * @param date "MM.RRRR".
 */
@Composable
internal fun StampCanvas(
    iso2: String,
    name: String,
    flag: String,
    date: String,
    ink: Color,
    modifier: Modifier = Modifier,
    /** Extra tilt on top of the country's own, used by the arrival animation. */
    extraRotation: Float = 0f,
) {
    val look = remember(iso2) { StampLook.of(iso2) }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .rotate(look.tiltDegrees + extraRotation),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            drawStampOutline(look.shape, ink.copy(alpha = INK_ALPHA))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            Text(
                text = flag,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = name.uppercase(),
                color = ink.copy(alpha = INK_ALPHA),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = date,
                color = ink.copy(alpha = INK_ALPHA),
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** What the country code decides: shape and tilt. */
internal data class StampLook(val shape: StampShape, val tiltDegrees: Float) {
    companion object {
        fun of(iso2: String): StampLook {
            val hash = iso2.uppercase().fold(HASH_SEED) { acc, char -> acc * HASH_STEP + char.code }
            val shape = StampShape.entries[Math.floorMod(hash, StampShape.entries.size)]
            // A second slice of the same number, so shape and tilt do not move in lockstep.
            val steps = Math.floorMod(hash / StampShape.entries.size, TILT_STEPS)
            val tilt = (steps.toFloat() / (TILT_STEPS - 1) * 2f - 1f) * MAX_TILT_DEGREES
            return StampLook(shape, tilt)
        }
    }
}

private fun DrawScope.drawStampOutline(shape: StampShape, color: Color) {
    val outer = Stroke(width = size.minDimension * OUTER_STROKE)
    val inner = Stroke(width = size.minDimension * INNER_STROKE)
    val margin = size.minDimension * OUTER_MARGIN
    val gap = size.minDimension * RING_GAP

    fun draw(inset: Float, stroke: Stroke) {
        val side = size.minDimension - inset * 2
        val topLeft = Offset(inset, inset)
        when (shape) {
            StampShape.Circle -> drawCircle(
                color = color,
                radius = side / 2f,
                center = center,
                style = stroke,
            )

            StampShape.RoundedRectangle -> drawRoundRect(
                color = color,
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = CornerRadius(side * ROUNDING),
                style = stroke,
            )

            StampShape.Octagon -> drawPath(octagon(center, side / 2f), color, style = stroke)
        }
    }
    draw(margin, outer)
    draw(margin + gap, inner)
}

/** A regular octagon with a flat top. */
private fun octagon(center: Offset, radius: Float): Path = Path().apply {
    val corners = 8
    // Vertices of a regular octagon sit between the axes, so the sides are flat to them.
    val reach = radius / cos(PI / corners).toFloat()
    for (i in 0 until corners) {
        val angle = PI / corners + i * 2 * PI / corners
        val x = center.x + (reach * cos(angle)).toFloat()
        val y = center.y + (reach * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private const val INK_ALPHA = 0.85f
private const val OUTER_STROKE = 0.030f
private const val INNER_STROKE = 0.014f
private const val OUTER_MARGIN = 0.04f
private const val RING_GAP = 0.055f
private const val ROUNDING = 0.18f
private const val HASH_SEED = 7
private const val HASH_STEP = 31
private const val TILT_STEPS = 13
private const val MAX_TILT_DEGREES = 6f
