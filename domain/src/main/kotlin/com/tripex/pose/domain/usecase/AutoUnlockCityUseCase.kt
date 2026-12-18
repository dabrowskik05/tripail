package com.tripex.pose.domain.usecase

import com.tripex.pose.core.di.DefaultDispatcher
import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.geo.RevealRadiusPolicy
import com.tripex.pose.domain.geo.TrailCorridor
import com.tripex.pose.domain.repository.GeocodingRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Unlocks the whole settlement the player is standing in (E5).
 *
 * Without this, visiting a city means erasing it a kilometre at a time — precisely the grinding
 * the game rejects. Staying put is read as "I am here", and the city is claimed in one go.
 *
 * **Only from inside.** The stop has to be within the inner half of the city's reveal radius.
 * A ring road, a motorway services on the edge of town, a traffic jam on the bypass — none of
 * those are visiting the city, and every one of them used to claim it.
 *
 * Only settlement-sized results count: a street address would unlock a block and a country would
 * unlock a continent, so both are ignored rather than clamped.
 */
@Singleton
class AutoUnlockCityUseCase
    @Inject
    constructor(
        private val geocoding: GeocodingRepository,
        private val unlockedPlaces: UnlockedPlaceRepository,
        private val unlockPlace: UnlockPlaceUseCase,
        private val events: DiscoveryEvents,
        @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    ) {
        sealed interface Result {
            data class Unlocked(val name: String, val radiusMeters: Double) : Result
            data object AlreadyOwned : Result

            /**
             * No settlement, or not deep enough inside one. Nothing is remembered about the
             * refusal: the next stop, closer to the centre, gets a fresh chance.
             */
            data object NothingHere : Result

            /** The geocoder could not be reached — nothing was decided about this place. */
            data object Offline : Result
        }

        /**
         * @param announce `false` for an import of old trips: the town opens quietly, without the
         *   cover animation, the name and the sound — the import ends with one summary instead.
         */
        suspend operator fun invoke(lat: Double, lng: Double, announce: Boolean = true): Result =
            withContext(defaultDispatcher) {
                val lookup = geocoding.reverseGeocode(lat, lng)
                if (lookup.isFailure) return@withContext Result.Offline
                val place = lookup.getOrNull() ?: return@withContext Result.NothingHere
                if (!place.isSettlement()) return@withContext Result.NothingHere

                val id = unlockPlace.idOf(place)
                if (unlockedPlaces.observeAll().first().any { it.id == id }) {
                    return@withContext Result.AlreadyOwned
                }

                // The same radius the city is about to be revealed with, so "the inner half" is
                // the inner half of what the player will actually see open up.
                val radius = RevealRadiusPolicy.radiusMeters(place)
                val fromCentre = TrailCorridor.distanceMeters(lat, lng, place.latitude, place.longitude)
                if (fromCentre > radius * INNER_SHARE) return@withContext Result.NothingHere

                // Announced first: the screen lays its cover over the city before the fog under
                // it is gone, otherwise the finished city flashes up before the animation starts.
                if (announce) {
                    events.emit(
                        DiscoveryEvent.CityDiscovered(
                            name = place.displayName,
                            lat = place.latitude,
                            lng = place.longitude,
                            radiusMeters = radius,
                        ),
                    )
                    delay(COVER_HEAD_START_MS)
                }

                // Earned by standing here: only "That's a mistake" can give it back.
                val unlocked = unlockPlace.unlock(
                    place = place,
                    radiusMeters = radius,
                    source = UnlockedPlaceRepository.Source.Auto,
                ).getOrElse { return@withContext Result.NothingHere }
                Result.Unlocked(place.displayName, unlocked.radiusMeters)
            }

        private fun Place.isSettlement(): Boolean = kind in SETTLEMENT_KINDS

        companion object {
            /** Share of the reveal radius that counts as "in the city". */
            const val INNER_SHARE = 0.5

            /** How long the cover gets to appear before the fog underneath is removed. */
            const val COVER_HEAD_START_MS = 120L

            private val SETTLEMENT_KINDS = setOf(
                PlaceKind.City,
                PlaceKind.Town,
                PlaceKind.Municipality,
                PlaceKind.Village,
            )
        }
    }
