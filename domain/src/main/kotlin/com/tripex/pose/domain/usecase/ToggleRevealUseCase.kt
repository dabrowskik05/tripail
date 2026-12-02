package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import com.tripex.pose.domain.repository.UnlockedRegionRepository
import javax.inject.Inject
import kotlinx.coroutines.delay

/**
 * Reveals or covers whatever the player selected (V3.4.5).
 *
 * The counterpart to [ResolveSearchSelectionUseCase]: that one describes, this one acts, and the
 * button between them is the player's decision. Both directions are deliberately here together —
 * "Reveal" and "Cover" are the same commitment read in opposite directions, and splitting them
 * across two classes invited them to drift.
 */
class ToggleRevealUseCase
    @Inject
    constructor(
        private val unlockRegion: UnlockRegionUseCase,
        private val regions: UnlockedRegionRepository,
        private val unlockPlace: UnlockPlaceUseCase,
        private val events: DiscoveryEvents,
    ) {
        suspend fun reveal(selection: SearchSelection): Result<Unit> = runCatching {
            when (val target = selection.target) {
                is RevealTarget.Region ->
                    unlockRegion(target.level, target.featureId).getOrThrow()

                is RevealTarget.Circle -> {
                    // A city found by hand opens with the same animation as one reached on foot.
                    events.emit(
                        DiscoveryEvent.CityDiscovered(
                            name = selection.label,
                            lat = target.place.latitude,
                            lng = target.place.longitude,
                            radiusMeters = target.radiusMeters,
                        ),
                    )
                    delay(AutoUnlockCityUseCase.COVER_HEAD_START_MS)
                    unlockPlace.unlock(
                        place = target.place,
                        radiusMeters = target.radiusMeters,
                        source = UnlockedPlaceRepository.Source.Manual,
                    ).getOrThrow()
                }

                // A country is navigated into, never claimed whole.
                is RevealTarget.Country -> Unit
            }
        }

        suspend fun cover(selection: SearchSelection): Result<Unit> = runCatching {
            if (!selection.canCover) return@runCatching
            when (val target = selection.target) {
                is RevealTarget.Region -> regions.lock(target.level, target.featureId)
                is RevealTarget.Circle -> unlockPlace.lock(target.place)
                is RevealTarget.Country -> Unit
            }
        }

        /**
         * "That's a mistake — cover it": the one way to give back a city the app unlocked on its
         * own (E5). Confirmed in the UI first; the trail walked there is not touched.
         */
        suspend fun undoMistake(selection: SearchSelection): Result<Unit> = runCatching {
            if (!selection.isEarned) return@runCatching
            val target = selection.target as? RevealTarget.Circle ?: return@runCatching
            unlockPlace.forget(target.place)
        }
    }
