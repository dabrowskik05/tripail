package com.tripex.pose.ui.importer

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.importer.ImportStateRepository
import com.tripex.pose.domain.importer.PhotoLocationSource
import com.tripex.pose.domain.importer.TimelineFileParser
import com.tripex.pose.domain.importer.UnrecognizedTimelineException
import com.tripex.pose.domain.usecase.ImportHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * One import at a time, from "pick" to "done" (E9). Leaving the screen ends the import with it:
 * what has been written stays, and nothing carries on unseen in the background.
 */
@HiltViewModel
internal class ImportViewModel @Inject constructor(
    private val importHistory: ImportHistoryUseCase,
    private val photos: PhotoLocationSource,
    private val parser: TimelineFileParser,
    private val state: ImportStateRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    enum class Problem { NotATimeline, NoPhotoAccess, Failed }

    sealed interface UiState {
        /** Waiting for a choice. [problem] is the reason the last attempt came to nothing. */
        data class Idle(val problem: Problem? = null) : UiState

        data class Running(val progress: ImportHistoryUseCase.Progress?) : UiState

        data class Done(val summary: ImportHistoryUseCase.Summary) : UiState

        /** Stopped by the player. Already-written points stay. */
        data object Stopped : UiState
    }

    private val _ui = MutableStateFlow<UiState>(UiState.Idle())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var job: Job? = null

    fun importPhotos() = run(null) { importHistory.fromPhotos(photos) }

    fun importFile(uri: Uri) = run(Problem.NotATimeline) {
        importHistory.fromTimeline(parser) {
            checkNotNull(context.contentResolver.openInputStream(uri)) { "No stream for $uri" }
        }
    }

    fun photoAccessRefused() {
        _ui.value = UiState.Idle(Problem.NoPhotoAccess)
    }

    fun stop() {
        job?.cancel()
        _ui.value = UiState.Stopped
    }

    fun reset() {
        _ui.value = UiState.Idle()
    }

    /** @param unreadable what an exception while *reading* means here; `null` = a plain failure. */
    private fun run(unreadable: Problem?, flow: () -> Flow<ImportHistoryUseCase.Progress>) {
        if (job?.isActive == true) return
        _ui.value = UiState.Running(null)
        job = viewModelScope.launch {
            // Starting an import answers the "have you travelled before?" card for good.
            state.markImportCardHandled()
            try {
                flow().collect { progress ->
                    _ui.value = if (progress is ImportHistoryUseCase.Progress.Finished) {
                        UiState.Done(progress.summary)
                    } else {
                        UiState.Running(progress)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (broken: UnrecognizedTimelineException) {
                _ui.value = UiState.Idle(unreadable ?: Problem.Failed)
            } catch (broken: Exception) {
                _ui.value = UiState.Idle(Problem.Failed)
            }
        }
    }
}
