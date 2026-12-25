package com.tripex.pose.ui.loading.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * The "Tripail" wordmark: a plain serif in ink (E12, "paper and ink").
 *
 * Deliberately simple and temporary-proof: the real logo is being redrawn separately, and until
 * then a quiet serif reads better than the old gradient picture, which was a different style
 * from everything else and unreadable on the light sky.
 */
@Composable
internal fun TripailLogo(
    palette: PaperPalette,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 56.sp,
) {
    Text(
        text = "Tripail",
        color = palette.ink,
        style = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            fontSize = fontSize,
            letterSpacing = 0.5.sp,
        ),
        modifier = modifier.semantics { heading() },
    )
}
