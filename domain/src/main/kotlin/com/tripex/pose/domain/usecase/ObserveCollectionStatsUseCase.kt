package com.tripex.pose.domain.usecase

import com.tripex.pose.core.di.DefaultDispatcher
import com.tripex.pose.domain.geo.CoverageResolutionPolicy
import com.tripex.pose.domain.geo.H3Converter
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.AreaKey
import com.tripex.pose.domain.geo.atlas.BoundaryFields
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.projection.GeometryOps
import com.tripex.pose.domain.repository.CountryStamp
import com.tripex.pose.domain.repository.CountryStampRepository
import com.tripex.pose.domain.repository.UnlockedAreaRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import com.tripex.pose.domain.repository.UnlockedRegionRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.transformLatest

/**
 * The things the player has *collected* in an area, as whole numbers (E8): "12 cities",
 * "regions 5/16", "4 countries". No fractions here — the share of ground is
 * [ObserveAreaCoverageUseCase]'s job.
 *
 * @param regionsTotal `0` when the country's regions are not known; the screen then shows no
 *   denominator rather than "5/0".
 */
data class CollectionStats(
    val cities: Int = 0,
    val regionsVisited: Int = 0,
    val regionsTotal: Int = 0,
    val countries: Int = 0,
)

/**
 * Counts cities, regions and countries per area without storing anything new.
 *
 * - A **city** belongs to the country (region) its centre lies in. `unlocked_place` has no such
 *   column, so the answer comes from the boundary tiles and is remembered per place.
 * - A **region** counts as visited when the trail touches it — at least one walked
 *   resolution-6 cell whose centre falls inside — when a city of it is discovered, or when the
 *   player revealed it by hand.
 * - A **country** is a passport stamp, grouped by the continent it lies on.
 *
 * Every tile lookup costs a few milliseconds and a long trip has hundreds, so the work is done in
 * small batches and the numbers are emitted after each one: the card is immediately right about
 * what is already known and fills in over a second or two. Answers are kept for the life of the
 * process; a new trail point cancels a pass in progress and the next one carries on from the
 * memo instead of from nothing.
 */
@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCollectionStatsUseCase
    @Inject
    constructor(
        private val boundaries: BoundaryGeometrySource,
        private val placeRepository: UnlockedPlaceRepository,
        private val regionRepository: UnlockedRegionRepository,
        private val trail: UnlockedAreaRepository,
        private val stamps: CountryStampRepository,
        private val h3: H3Converter,
        @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    ) {
        /** `""` means "looked, found nothing" — so that a sea or a gap is not asked about again. */
        // Typed as MutableMap on purpose: on a ConcurrentHashMap `key in map` calls the legacy
        // `contains`, which looks at the VALUES.
        private val placeCountry: MutableMap<String, String> = ConcurrentHashMap()
        private val placeRegion: MutableMap<String, String> = ConcurrentHashMap()
        private val cellRegion: MutableMap<Long, RegionHit> = ConcurrentHashMap()
        private val countryContinent: MutableMap<String, String> = ConcurrentHashMap()
        private val regionIdsOfCountry: MutableMap<String, List<String>> = ConcurrentHashMap()

        private data class RegionHit(val iso2: String, val regionId: String)

        private class Snapshot(
            val places: List<UnlockedPlaceRepository.UnlockedPlace>,
            val regions: List<UnlockedRegionRepository.UnlockedRegion>,
            val farParents: List<Long>,
        )

        operator fun invoke(area: AreaKey): Flow<CollectionStats> =
            when (area) {
                is AreaKey.Country -> country(area.iso2.uppercase())
                is AreaKey.Region -> region(area.id)
                is AreaKey.Continent -> continent(area.id.name)
                is AreaKey.City -> flowOf(CollectionStats())
            }
                .distinctUntilChanged()
                .flowOn(defaultDispatcher)

        // region ---------------------------------------------------------------- country

        private fun country(iso2: String): Flow<CollectionStats> = flow {
            val regionIds = regionIdsOfCountry.getOrPut(iso2) { boundaries.regionIds(iso2) }
            val regionSet = regionIds.toSet()
            val box = boundaries.rings(AdminLevel.Adm0, iso2).getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { GeometryOps.boundsOf(it) }

            emitAll(
                snapshots().transformLatest { snapshot ->
                    val cells = snapshot.farParents.mapTo(HashSet()) { h3.parentOf(it, REGION_RESOLUTION) }
                    val inBox = if (box == null) cells.toList() else cells.filter { cell ->
                        val (lat, lng) = h3.cellCenter(cell)
                        lat in box.south..box.north && lng in box.west..box.east
                    }
                    while (true) {
                        emit(countryStats(iso2, regionSet, snapshot, inBox))
                        val pending = pendingForCountry(iso2, snapshot, inBox)
                        if (pending.isEmpty()) break
                        pending.forEach { it() }
                    }
                },
            )
        }

        private fun countryStats(
            iso2: String,
            regionSet: Set<String>,
            snapshot: Snapshot,
            cells: List<Long>,
        ): CollectionStats {
            val visited = HashSet<String>()
            for (cell in cells) {
                val hit = cellRegion[cell] ?: continue
                val base = BoundaryFields.baseRegionId(hit.regionId)
                if (hit.iso2 == iso2 && base in regionSet) visited += base
            }
            var cities = 0
            for (place in snapshot.places) {
                if (placeCountry[place.id] != iso2) continue
                cities++
                placeRegion[place.id]?.let(BoundaryFields::baseRegionId)?.takeIf { it in regionSet }
                    ?.let { visited += it }
            }
            for (region in snapshot.regions) {
                val base = BoundaryFields.baseRegionId(region.featureId)
                if (region.level == AdminLevel.Adm1 && base in regionSet) visited += base
            }
            return CollectionStats(cities = cities, regionsVisited = visited.size, regionsTotal = regionSet.size)
        }

        /** One batch of lookups, each a closure so the caller can stop between them. */
        private fun pendingForCountry(
            iso2: String,
            snapshot: Snapshot,
            cells: List<Long>,
        ): List<suspend () -> Unit> {
            val work = ArrayList<suspend () -> Unit>()
            for (place in snapshot.places) {
                if (work.size >= BATCH) break
                if (place.id !in placeCountry) work += { resolvePlaceCountry(place) }
            }
            for (place in snapshot.places) {
                if (work.size >= BATCH) break
                if (placeCountry[place.id] == iso2 && place.id !in placeRegion) work += { resolvePlaceRegion(place) }
            }
            for (cell in cells) {
                if (work.size >= BATCH) break
                if (cell !in cellRegion) work += { resolveCell(cell) }
            }
            return work
        }

        // region ---------------------------------------------------------------- region

        private fun region(regionId: String): Flow<CollectionStats> =
            snapshots().transformLatest { snapshot ->
                while (true) {
                    // Any island of the region counts: a town on one of them is in the region too.
                    val base = BoundaryFields.baseRegionId(regionId)
                    emit(
                        CollectionStats(
                            cities = snapshot.places.count {
                                placeRegion[it.id]?.let(BoundaryFields::baseRegionId) == base
                            },
                        ),
                    )
                    val pending = snapshot.places.filter { it.id !in placeRegion }.take(BATCH)
                    if (pending.isEmpty()) break
                    pending.forEach { resolvePlaceRegion(it) }
                }
            }

        // region ---------------------------------------------------------------- continent

        private fun continent(continentName: String): Flow<CollectionStats> =
            stamps.observeAll().transformLatest { all ->
                while (true) {
                    emit(CollectionStats(countries = all.count { countryContinent[it.iso2] == continentName }))
                    val pending = all.filter { it.iso2 !in countryContinent }.take(BATCH)
                    if (pending.isEmpty()) break
                    pending.forEach { resolveContinent(it) }
                }
            }

        // region ---------------------------------------------------------------- lookups

        private fun snapshots(): Flow<Snapshot> =
            combine(
                placeRepository.observeAll(),
                regionRepository.observeAll(),
                trail.observeFar(),
            ) { places, regions, far -> Snapshot(places, regions, far) }

        private suspend fun resolvePlaceCountry(place: UnlockedPlaceRepository.UnlockedPlace) {
            val feature = boundaries.featureAt(AdminLevel.Adm0, place.latitude, place.longitude)
            placeCountry[place.id] = feature?.id?.uppercase().orEmpty()
        }

        private suspend fun resolvePlaceRegion(place: UnlockedPlaceRepository.UnlockedPlace) {
            val feature = boundaries.featureAt(AdminLevel.Adm1, place.latitude, place.longitude)
            placeRegion[place.id] = feature?.id.orEmpty()
        }

        private suspend fun resolveCell(cell: Long) {
            val (lat, lng) = h3.cellCenter(cell)
            val feature = boundaries.featureAt(AdminLevel.Adm1, lat, lng)
            cellRegion[cell] = if (feature == null) {
                RegionHit("", "")
            } else {
                RegionHit(feature.countryIso2?.uppercase().orEmpty(), feature.id)
            }
        }

        private suspend fun resolveContinent(stamp: CountryStamp) {
            val feature = boundaries.feature(AdminLevel.Adm0, stamp.iso2)
            countryContinent[stamp.iso2] = feature?.continentId.orEmpty()
        }

        private companion object {
            /** Region membership of a walked cell is read at this resolution (~36 km²). */
            const val REGION_RESOLUTION = CoverageResolutionPolicy.RESOLUTION_FINE

            /** Lookups per pass; the numbers are emitted again after each one. */
            const val BATCH = 24
        }
    }
