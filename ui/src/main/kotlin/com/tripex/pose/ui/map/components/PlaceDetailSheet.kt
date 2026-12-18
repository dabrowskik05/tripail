package com.tripex.pose.ui.map.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.usecase.RevealTarget
import com.tripex.pose.domain.usecase.SearchSelection
import com.tripex.pose.ui.R
import com.tripex.pose.ui.components.ChunkyButton
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.TripailTheme

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Supporting text sits back from the name without needing a second ink colour. */
private const val SECONDARY_ALPHA = 0.7f

/**
 * What the player selected, and what they can do about it (V3.4.5).
 *
 * One panel, two entry points: a search result and a tap on a city open exactly this. The rule
 * for the buttons is that there is never a choice between revealing and covering — a place is
 * one or the other, so it offers one action. There is no close button: picking something else
 * replaces the sheet, and system back dismisses it.
 *
 * "Cover" is absent for ground that was earned rather than chosen (a city unlocked by standing
 * in it) and for countries, which are entered rather than owned.
 */
@Composable
internal fun PlaceDetailSheet(
    selection: SearchSelection,
    isApplying: Boolean,
    onReveal: () -> Unit,
    onCover: () -> Unit,
    modifier: Modifier = Modifier,
    /** Confirmed "That's a mistake" for an earned city. */
    onUndoMistake: () -> Unit = {},
    /** "What to see here": opens the nearby sheet around this town (E10). */
    onSights: () -> Unit = {},
    note: String = "",
    onNoteChange: (String) -> Unit = {},
    onNoteSaved: () -> Unit = {},
) {
    val cartoon = LocalCartoonStyle.current
    val isCountry = selection.target is RevealTarget.Country
    var confirmUndo by remember(selection.label) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SheetShape,
        color = cartoon.paperBg,
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = selection.label,
                style = MaterialTheme.typography.headlineSmall,
                color = cartoon.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(selection.kind.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = cartoon.inkPrimary.copy(alpha = SECONDARY_ALPHA),
            )
            if (selection.context.isNotEmpty()) {
                Text(
                    text = selection.context.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cartoon.inkPrimary.copy(alpha = SECONDARY_ALPHA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val ownedTown = selection.isRevealed && selection.target is RevealTarget.Circle

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    // Entering a country is the action; there is nothing here to claim.
                    isCountry -> Unit

                    selection.isRevealed && selection.canCover -> ChunkyButton(
                        text = stringResource(
                            if (isApplying) R.string.place_working else R.string.place_cover,
                        ),
                        onClick = onCover,
                        enabled = !isApplying,
                    )

                    !selection.isRevealed -> ChunkyButton(
                        text = stringResource(
                            if (isApplying) R.string.place_working else R.string.place_reveal,
                        ),
                        onClick = onReveal,
                        enabled = !isApplying,
                    )

                    // Revealed, but earned rather than chosen: it stays — unless it is a mistake.
                    else -> Column {
                        Text(
                            text = stringResource(R.string.place_earned),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cartoon.inkPrimary.copy(alpha = SECONDARY_ALPHA),
                        )
                        if (selection.isEarned) {
                            TextButton(onClick = { confirmUndo = true }, enabled = !isApplying) {
                                Text(
                                    text = stringResource(R.string.place_undo_mistake),
                                    color = cartoon.inkPrimary,
                                )
                            }
                        }
                    }
                }

            }

            // Only for a town that is yours: what to see around it, and a few words of your own.
            // Both stay folded so that the sheet never grows past a short card.
            if (ownedTown) {
                TextButton(onClick = onSights) {
                    Text(stringResource(R.string.nearby_see_here), color = cartoon.inkPrimary)
                }
                NoteSection(
                    townName = selection.label,
                    note = note,
                    onNoteChange = onNoteChange,
                    onNoteSaved = onNoteSaved,
                )
            }
        }
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text(stringResource(R.string.place_undo_title, selection.label)) },
            text = { Text(stringResource(R.string.place_undo_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmUndo = false
                    onUndoMistake()
                }) { Text(stringResource(R.string.place_undo_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUndo = false }) {
                    Text(stringResource(R.string.place_undo_keep))
                }
            },
        )
    }
}

/** "Add what was good here" — folded until opened; sharing sends it as plain text. */
@Composable
private fun NoteSection(
    townName: String,
    note: String,
    onNoteChange: (String) -> Unit,
    onNoteSaved: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember(townName) { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    val shareText = stringResource(R.string.note_share_text, townName, note)

    TextButton(onClick = { open = !open }) {
        Text(
            text = stringResource(if (note.isBlank()) R.string.note_add else R.string.note_title),
            color = cartoon.inkPrimary,
        )
    }
    if (open) {
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            placeholder = { Text(stringResource(R.string.note_hint)) },
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged {
                    // Saved the moment the field loses focus, not on every letter.
                    if (hadFocus && !it.isFocused) onNoteSaved()
                    hadFocus = it.isFocused
                },
        )
        if (note.isNotBlank()) {
            TextButton(
                onClick = {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(android.content.Intent.createChooser(send, null))
                },
            ) { Text(stringResource(R.string.note_share), color = cartoon.inkPrimary) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceDetailSheetPreview() {
    TripailTheme {
        PlaceDetailSheet(
            selection = SearchSelection(
                label = "Skierniewice",
                kind = PlaceKind.City,
                context = listOf("łódzkie", "Polska"),
                latitude = 51.95,
                longitude = 20.15,
                bounds = null,
                target = RevealTarget.Circle(
                    place = com.tripex.pose.domain.geo.Place("Skierniewice", 51.95, 20.15),
                    radiusMeters = 5_000.0,
                ),
                isRevealed = false,
                canCover = false,
            ),
            isApplying = false,
            onReveal = {},
            onCover = {},
        )
    }
}
