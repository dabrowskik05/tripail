package com.tripex.pose.ui.map.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.repository.PlaceNoteRepository
import com.tripex.pose.domain.usecase.UnlockPlaceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The player's note on the town whose sheet is open (E10). Saved when the field loses focus. */
@HiltViewModel
class PlaceNoteViewModel @Inject constructor(
    private val notes: PlaceNoteRepository,
    private val unlockPlace: UnlockPlaceUseCase,
) : ViewModel() {

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    private var placeId: String? = null

    /** Called whenever another town's sheet opens. */
    fun open(place: Place) {
        val id = unlockPlace.idOf(place)
        if (id == placeId) return
        placeId = id
        _text.value = ""
        viewModelScope.launch { _text.value = notes.get(id) }
    }

    private var pendingSave: Job? = null

    /**
     * Typing saves itself half a second after the last letter. Waiting for the field to lose focus
     * would lose the note whenever the card is closed by a touch on the map. The town's id is
     * taken **now**, so a save that lands after another town was opened still goes to the right one.
     */
    fun edit(text: String) {
        val value = text.take(MAX_LENGTH)
        _text.value = value
        val id = placeId ?: return
        pendingSave?.cancel()
        unsaved = id to value
        pendingSave = viewModelScope.launch {
            delay(SAVE_DELAY_MS)
            unsaved = null
            notes.save(id, value)
        }
    }

    /**
     * The field lost focus: no need to wait any longer. Only what was actually typed is written —
     * by now another town may be open, and its empty field must not overwrite its note.
     */
    fun save() {
        val (id, value) = unsaved ?: return
        unsaved = null
        pendingSave?.cancel()
        viewModelScope.launch { notes.save(id, value) }
    }

    private var unsaved: Pair<String, String>? = null

    private companion object {
        const val MAX_LENGTH = 2_000
        const val SAVE_DELAY_MS = 500L
    }
}
