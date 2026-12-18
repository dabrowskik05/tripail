package com.tripex.pose.ui.travel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tripex.pose.ui.R
import com.tripex.pose.ui.theme.LocalCartoonStyle

/**
 * What "Discover" offers (E6): two big rows, one sentence each, nothing to learn.
 *
 * While a trip is on, the second row ends it instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiscoverSheet(
    travelActive: Boolean,
    travelDays: Int?,
    onJustHere: () -> Unit,
    onStartTravel: () -> Unit,
    onStopTravel: () -> Unit,
    onNearby: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cartoon.paperBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetRow(
                icon = { DotIcon(DiscoverTeal) },
                title = stringResource(R.string.discover_here_title),
                body = stringResource(R.string.discover_here_body),
                onClick = {
                    onDismiss()
                    onJustHere()
                },
            )
            if (travelActive) {
                SheetRow(
                    icon = { DotIcon(StopRed) },
                    title = stringResource(R.string.discover_stop_title),
                    body = stringResource(R.string.discover_stop_body),
                    onClick = {
                        onDismiss()
                        onStopTravel()
                    },
                )
            } else {
                SheetRow(
                    icon = { TrailIcon(DiscoverTeal) },
                    title = stringResource(R.string.discover_trip_title),
                    body = if (travelDays == null) {
                        stringResource(R.string.discover_trip_body_unlimited)
                    } else {
                        pluralStringResource(R.plurals.discover_trip_body, travelDays, travelDays)
                    },
                    onClick = {
                        onDismiss()
                        onStartTravel()
                    },
                )
            }
            // A link, not a third big choice: what is worth seeing that the map has not shown yet.
            TextButton(onClick = {
                onDismiss()
                onNearby()
            }) {
                Text(stringResource(R.string.nearby_title), color = cartoon.inkPrimary)
            }
        }
    }
}

@Composable
private fun SheetRow(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    onClick: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        // A tint of the ink, not white: white rows would glare on the navy sheet at night.
        color = cartoon.inkPrimary.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            icon()
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = cartoon.inkPrimary)
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cartoon.inkPrimary.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/** A single spot. */
@Composable
private fun DotIcon(color: Color) {
    Canvas(Modifier.size(32.dp)) {
        drawCircle(color.copy(alpha = 0.25f), radius = size.minDimension / 2)
        drawCircle(color, radius = size.minDimension / 5)
    }
}

/** A dotted route between two spots. */
@Composable
private fun TrailIcon(color: Color) {
    Canvas(Modifier.size(32.dp)) {
        val start = Offset(size.width * 0.15f, size.height * 0.8f)
        val end = Offset(size.width * 0.85f, size.height * 0.2f)
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
        )
        drawCircle(color, radius = 4.dp.toPx(), center = start)
        drawCircle(color, radius = 4.dp.toPx(), center = end)
    }
}

internal val DiscoverTeal = Color(0xFF4A8B80)
private val StopRed = Color(0xFFC76345)
