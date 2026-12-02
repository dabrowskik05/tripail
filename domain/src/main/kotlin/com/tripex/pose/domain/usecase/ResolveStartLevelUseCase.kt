package com.tripex.pose.domain.usecase

import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.projection.GeometryOps
import com.tripex.pose.domain.location.TrackingSessionRepository
import com.tripex.pose.domain.repository.UnlockedAreaRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Where the app opens (E7, change 1). */
sealed interface StartLevel {
    data object World : StartLevel

    data class Country(val iso2: String, val continentId: String, val bounds: GeoBounds) : StartLevel
}

/**
 * Opens on the country the player is in — or was last in — instead of on the whole planet.
 *
 * Only what is already on the phone is used: the last tracked fix, then the newest trail point,
 * then the newest discovered place. No location request at startup (E6: nothing is asked for
 * until the player chooses). Nothing known → the world.
 */
class ResolveStartLevelUseCase
    @Inject
    constructor(
        private val session: TrackingSessionRepository,
        private val trail: UnlockedAreaRepository,
        private val places: UnlockedPlaceRepository,
        private val boundaries: BoundaryGeometrySource,
    ) {
        suspend operator fun invoke(): StartLevel = runCatching {
            val (lat, lng) = lastKnownPosition() ?: return StartLevel.World
            val country = boundaries.featureAt(AdminLevel.Adm0, lat, lng) ?: return StartLevel.World
            val continent = country.continentId?.takeIf { it.isNotBlank() } ?: return StartLevel.World
            val rings = boundaries.rings(AdminLevel.Adm0, country.id).getOrNull()
                ?.takeIf { it.isNotEmpty() } ?: return StartLevel.World
            StartLevel.Country(country.id, continent, GeometryOps.mainlandBounds(rings))
        }.getOrDefault(StartLevel.World)

        private suspend fun lastKnownPosition(): Pair<Double, Double>? {
            session.load().lastFix?.let { return it.latitude to it.longitude }
            trail.observePoints().first().maxByOrNull { it.discoveredAt }
                ?.let { return it.latitude to it.longitude }
            return places.observeAll().first().maxByOrNull { it.unlockedAt }
                ?.let { it.latitude to it.longitude }
        }
    }
