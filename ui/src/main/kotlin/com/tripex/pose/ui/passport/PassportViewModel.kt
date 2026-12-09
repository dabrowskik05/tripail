package com.tripex.pose.ui.passport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.repository.CountryStampRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

/** One stamp as the passport shows it. [continent] is `null` until the bundle has answered. */
internal data class StampPage(val iso2: String, val firstAt: Long, val continent: ContinentId?)

/**
 * The passport: every stamp, newest first.
 *
 * The continent only colours the ink. Finding it means a lookup in the boundary tiles, so the
 * stamps appear at once in plain ink and take their colour one by one as the answers come in —
 * the page is never held back for a colour.
 */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
internal class PassportViewModel @Inject constructor(
    stamps: CountryStampRepository,
    private val boundaries: BoundaryGeometrySource,
) : ViewModel() {

    /** `""` = looked, no continent known. A MutableMap so that `in` means "has the key". */
    private val continents: MutableMap<String, String> = ConcurrentHashMap()

    /** `null` while the first answer is on its way, so an empty passport is not flashed at first. */
    val pages: StateFlow<List<StampPage>?> = stamps.observeAll()
        .transformLatest { all ->
            while (true) {
                emit(all.sortedByDescending { it.firstAt }.map { StampPage(it.iso2, it.firstAt, continentOf(it.iso2)) })
                val next = all.firstOrNull { it.iso2 !in continents } ?: break
                val name = boundaries.feature(AdminLevel.Adm0, next.iso2)?.continentId
                continents[next.iso2] = name.orEmpty()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun continentOf(iso2: String): ContinentId? =
        continents[iso2]?.takeIf { it.isNotEmpty() }?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
