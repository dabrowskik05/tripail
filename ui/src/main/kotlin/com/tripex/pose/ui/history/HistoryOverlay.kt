package com.tripex.pose.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripex.pose.ui.theme.LocalCartoonStyle

/**
 * The cover of "My story" (E10): the month, large, on a card of paper — and nothing else. It takes
 * the touch away from the map for as long as the story runs, because a touch means "stop".
 */
@Composable
internal fun HistoryOverlay(label: String, onStop: () -> Unit, modifier: Modifier = Modifier) {
    val cartoon = LocalCartoonStyle.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onStop)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = cartoon.paperBg,
            shadowElevation = 6.dp,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text(
                text = label.replaceFirstChar { it.uppercase() },
                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 34.sp, color = cartoon.inkPrimary),
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
            )
        }
    }
}
