package com.tripex.pose.ui.nearby

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tripex.pose.domain.usecase.NearbyItem
import com.tripex.pose.ui.R
import com.tripex.pose.ui.theme.LocalCartoonStyle
import java.net.URL
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SHOWN_AT_FIRST = 3
private val ThumbSize = 52.dp

/**
 * "Nearby / what to see" (E10): three things, and "More" for the rest — never a long list.
 * One sheet for both ways in: from "Discover" (around you) and from a discovered town.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NearbySheet(
    title: String,
    state: NearbyViewModel.UiState,
    onPick: (NearbyItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current
    var expanded by remember(state) { mutableStateOf(false) }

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
            Text(title, style = MaterialTheme.typography.titleLarge, color = cartoon.inkPrimary)
            when (state) {
                NearbyViewModel.UiState.Loading -> CircularProgressIndicator(
                    color = cartoon.accentPink,
                    modifier = Modifier.size(28.dp),
                )

                NearbyViewModel.UiState.Offline -> Note(stringResource(R.string.nearby_offline))
                NearbyViewModel.UiState.NoPosition -> Note(stringResource(R.string.discover_no_position))
                is NearbyViewModel.UiState.Loaded -> {
                    if (state.items.isEmpty()) {
                        Note(stringResource(R.string.nearby_empty))
                    } else {
                        val shown = if (expanded) state.items else state.items.take(SHOWN_AT_FIRST)
                        shown.forEach { item -> NearbyRow(item, onClick = { onPick(item) }) }
                        if (!expanded && state.items.size > SHOWN_AT_FIRST) {
                            TextButton(onClick = { expanded = true }) {
                                Text(stringResource(R.string.nearby_more), color = cartoon.inkPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    val cartoon = LocalCartoonStyle.current
    Text(text, style = MaterialTheme.typography.bodyLarge, color = cartoon.inkPrimary)
}

@Composable
private fun NearbyRow(item: NearbyItem, onClick: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Thumbnail(item.place.thumbnailUrl)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                item.place.title,
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                distanceText(item.distanceMeters),
                style = MaterialTheme.typography.bodyMedium,
                color = cartoon.inkPrimary.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun distanceText(meters: Double): String =
    if (meters < 1_000) {
        stringResource(R.string.nearby_distance_m, ((meters / 10).roundToInt() * 10))
    } else {
        stringResource(R.string.nearby_distance_km, (meters / 1_000).roundToInt())
    }

/** A small picture, or a quiet blank square. Pictures are 200 px and kept for the session. */
@Composable
private fun Thumbnail(url: String?) {
    val cartoon = LocalCartoonStyle.current
    val bitmap by produceState<Bitmap?>(initialValue = url?.let { Thumbnails[it] }, url) {
        if (url == null || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }?.also { Thumbnails.put(url, it) }
    }
    val shape = RoundedCornerShape(12.dp)
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(ThumbSize).clip(shape),
        )
    } else {
        Box(Modifier.size(ThumbSize).clip(shape).background(cartoon.inkPrimary.copy(alpha = 0.08f)))
    }
}

private const val THUMBNAILS_KEPT = 24
private val Thumbnails = LruCache<String, Bitmap>(THUMBNAILS_KEPT)
