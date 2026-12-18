package com.tripex.pose.ui.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.importer.ImportStateRepository
import com.tripex.pose.ui.R
import com.tripex.pose.ui.components.ChunkyButton
import com.tripex.pose.ui.theme.LocalCartoonStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Whether to offer the import once, on the map (E9). Answering either way — "Load" or "Not now" —
 * ends the offer for good; the same thing stays in the settings.
 */
@HiltViewModel
internal class ImportHintViewModel @Inject constructor(
    private val state: ImportStateRepository,
) : ViewModel() {

    private val _visible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    init {
        viewModelScope.launch { _visible.value = !state.isImportCardHandled() }
    }

    fun answered() {
        _visible.value = false
        viewModelScope.launch { state.markImportCardHandled() }
    }
}

/** "Travelled before?" — a card, not a dialog: it waits and asks nothing of anyone busy (E9). */
@Composable
internal fun ImportHintCard(
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cartoon = LocalCartoonStyle.current
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = cartoon.paperBg,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.import_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChunkyButton(text = stringResource(R.string.import_card_accept), onClick = onAccept)
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.trip_hint_later), color = cartoon.inkPrimary)
                }
            }
        }
    }
}
