package com.tripex.pose.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.geo.FogComposer
import com.tripex.pose.domain.geo.FogLayers
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.usecase.ObserveFogGeoJsonUseCase
import com.tripex.pose.domain.usecase.ResolveStartLevelUseCase
import com.tripex.pose.domain.usecase.StartLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One picture of the map as it was, with the month it belongs to. */
class HistoryFrame(val label: String, val fog: FogLayers)

/**
 * "My story" (E10): the map re-drawn from the day the first place was discovered until today, in
 * about twelve seconds, with the month written large at the top.
 *
 * The frame shown is chosen by the **clock**, not by a counter: if a frame takes longer to build
 * than its slot, the next ones are skipped and the story still ends on time. That is the answer
 * to "a step over 200 ms should mean fewer steps" — the steps thin out by themselves, and the UI
 * thread is never involved, since every frame is built on the default dispatcher.
 */
@HiltViewModel
class HistoryPlaybackViewModel @Inject constructor(
    private val fog: ObserveFogGeoJsonUseCase,
    private val startLevel: ResolveStartLevelUseCase,
) : ViewModel() {

    private val _frame = MutableStateFlow<HistoryFrame?>(null)

    /** `null` when nothing is playing — the live map is shown. */
    val frame: StateFlow<HistoryFrame?> = _frame.asStateFlow()

    private val _camera = Channel<GeoBounds>(Channel.BUFFERED)

    /** The country the story is told in. */
    val camera = _camera.receiveAsFlow()

    private var job: Job? = null

    fun play() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val snapshot = fog.loadSnapshot()
            val first = (snapshot.points.map { it.discoveredAt } + snapshot.places.map { it.unlockedAt })
                .filter { it > 0 }
                .minOrNull() ?: return@launch
            val now = System.currentTimeMillis()
            if (first >= now) return@launch

            (startLevel() as? StartLevel.Country)?.let { _camera.send(it.bounds) }

            // One composer for the whole story: finished trips are built once and reused.
            val composer = FogComposer()
            val started = System.nanoTime()
            var shown = -1
            while (isActive) {
                val elapsedMs = (System.nanoTime() - started) / NANOS_PER_MS
                val step = (elapsedMs / STEP_MS).toInt().coerceAtMost(STEPS)
                if (step != shown) {
                    shown = step
                    val until = first + (now - first) * step / STEPS
                    val layers = withContext(Dispatchers.Default) { fog.snapshot(snapshot, until, composer) }
                    _frame.value = HistoryFrame(monthOf(until), layers)
                }
                if (step >= STEPS) break
                delay(FRAME_PAUSE_MS)
            }
            // Today, held for a moment, and then the live map comes back by itself.
            delay(HOLD_END_MS)
            _frame.value = null
        }
    }

    /** A touch anywhere: stop and go back to now. */
    fun stop() {
        job?.cancel()
        _frame.value = null
    }

    private fun monthOf(atMs: Long): String =
        DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())
            .format(Instant.ofEpochMilli(atMs).atZone(ZoneId.systemDefault()))

    private companion object {
        const val STEPS = 60
        const val STEP_MS = 200L
        const val NANOS_PER_MS = 1_000_000L
        const val FRAME_PAUSE_MS = 16L
        const val HOLD_END_MS = 1_500L
    }
}
