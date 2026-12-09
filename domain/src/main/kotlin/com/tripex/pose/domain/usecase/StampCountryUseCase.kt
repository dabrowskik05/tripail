package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.H3Config
import com.tripex.pose.domain.geo.H3Converter
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.repository.CountryStampRepository
import com.tripex.pose.domain.settings.AppLanguageRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Puts a stamp in the passport the first time the player is physically in a country (E8).
 *
 * A point-in-polygon against the boundary tiles is not free, so it only runs when the fix moved
 * into another trail-sized cell, and the answer for that cell is remembered: standing in one
 * place, or driving across one country, costs one lookup per ~350 m rather than one per fix.
 *
 * The plan asked for the coarse "area" cell here. That cell is ~16 km wide, and a border town
 * (Cieszyn and Český Těšín are 900 m apart) sits in a single one of them — the crossing would
 * never have been noticed. The trail cell is fine enough to see it and still coarse enough to
 * keep the lookups rare.
 *
 * **Only for being there.** The search bar's "Reveal" does not call this: a passport is proof of
 * presence. The tracking service, "Just here" and the history import do.
 */
@Singleton
class StampCountryUseCase
    @Inject
    constructor(
        private val boundaries: BoundaryGeometrySource,
        private val stamps: CountryStampRepository,
        private val h3: H3Converter,
        private val events: DiscoveryEvents,
        private val language: AppLanguageRepository,
    ) {
        private val mutex = Mutex()
        private var lastCell: Long? = null
        private var lastIso2: String? = null

        /**
         * @param announce `false` for an import: a stamp for a trip made years ago is added
         *   quietly, without a celebration.
         * @return the country code when a **new** stamp was added, otherwise `null`.
         */
        suspend operator fun invoke(
            lat: Double,
            lng: Double,
            atMs: Long = System.currentTimeMillis(),
            announce: Boolean = true,
        ): String? = mutex.withLock {
            val cell = runCatching { h3.parentOf(h3.cellAt(lat, lng), H3Config.TRAIL_RESOLUTION) }
                .getOrNull() ?: return@withLock null
            if (cell == lastCell) return@withLock null

            // At sea or before the bundle is ready there is no answer — and nothing is
            // remembered, so the next fix asks again.
            val feature = boundaries.featureAt(AdminLevel.Adm0, lat, lng) ?: return@withLock null
            lastCell = cell

            val iso2 = feature.id.trim().uppercase()
            if (iso2.length != ISO2_LENGTH || iso2 == lastIso2) return@withLock null
            lastIso2 = iso2

            if (!stamps.add(iso2, atMs)) return@withLock null
            if (announce) {
                events.emit(
                    DiscoveryEvent.CountryEntered(
                        iso2 = iso2,
                        name = feature.nameIn(language.observe().first()),
                        continentId = feature.continentId,
                        atMs = atMs,
                    ),
                )
            }
            iso2
        }

        private companion object {
            const val ISO2_LENGTH = 2
        }
    }
