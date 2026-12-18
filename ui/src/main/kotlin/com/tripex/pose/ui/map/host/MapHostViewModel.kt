package com.tripex.pose.ui.map.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.toArgb
import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.discovery.DiscoveryEvents
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.geo.atlas.BoundaryGeometrySource
import com.tripex.pose.domain.geo.atlas.BoundaryTilesProvider
import com.tripex.pose.domain.repository.FlightArc
import com.tripex.pose.domain.repository.FlightArcRepository
import com.tripex.pose.domain.repository.UnlockedPlaceRepository
import com.tripex.pose.ui.continent.ContinentPalette
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import com.tripex.pose.domain.location.DomainLocation
import com.tripex.pose.domain.location.LocationTracker
import com.tripex.pose.domain.map.MapStyleProvider
import com.tripex.pose.domain.usecase.ObserveFogGeoJsonUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Supplies the single map surface: where the basemap and the boundary tiles come from, and the
 * one global parchment stream.
 *
 * There is exactly one subscription to the wash for the whole app. Each level used to open its
 * own, which meant three copies of the GeoJSON string being rebuilt in parallel.
 *
 * The wash does not follow the camera: it is one geometry for the whole world, so zooming never
 * changes the shape of what has been discovered.
 */
@HiltViewModel
class MapHostViewModel @Inject constructor(
    mapStyleProvider: MapStyleProvider,
    tilesProvider: BoundaryTilesProvider,
    private val observeFogGeoJson: ObserveFogGeoJsonUseCase,
    locationTracker: LocationTracker,
    unlockedPlaces: UnlockedPlaceRepository,
    private val boundaries: BoundaryGeometrySource,
    discoveryEvents: DiscoveryEvents,
    flightArcs: FlightArcRepository,
) : ViewModel() {

    /** Flights as gently bent lines, drawn dashed over the fog (E6). */
    val flights: StateFlow<String?> = flightArcs.observeAll()
        .map<List<FlightArc>, String?> { arcs ->
            val features = arcs.joinToString(",") { arc ->
                val coords = FlightPath.points(arc).joinToString(",") { (lng, lat) -> "[$lng,$lat]" }
                """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coords]}}"""
            }
            """{"type":"FeatureCollection","features":[$features]}"""
        }
        .catch { emit(null) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Cities, regions and countries discovered right now — for the celebration (E5). */
    val discoveries: SharedFlow<DiscoveryEvent> = discoveryEvents.events

    /** Continent per discovered city; looked up once per city, never per emission. */
    private val continentOf = HashMap<String, String?>()

    /** Discovered cities as GeoJSON points, each with its continent's colour. */
    val discoveredPlaces: StateFlow<String?> = unlockedPlaces.observeAll()
        .map<List<UnlockedPlaceRepository.UnlockedPlace>, String?> { places ->
            val features = places.map { place ->
                val continent = continentOf.getOrPut(place.id) {
                    boundaries.featureAt(AdminLevel.Adm0, place.latitude, place.longitude)?.continentId
                }
                val color = continent
                    ?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }
                    ?.let { ContinentPalette.fill(it) }
                    ?: DEFAULT_DOT
                val hex = String.format(Locale.ROOT, "#%06X", 0xFFFFFF and color.toArgb())
                """{"type":"Feature","properties":{"color":"$hex"},"geometry":""" +
                    """{"type":"Point","coordinates":[${place.longitude},${place.latitude}]}}"""
            }
            """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""
        }
        .catch { emit(null) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Night lanterns: one point per discovered town, with `r` = its radius in km / 40, which is
     * what the glow's size is scaled from (E10).
     */
    val lanterns: StateFlow<String?> = unlockedPlaces.observeAll()
        .map<List<UnlockedPlaceRepository.UnlockedPlace>, String?> { places ->
            val features = places.joinToString(",") { place ->
                val r = String.format(Locale.ROOT, "%.4f", place.radiusMeters / METERS_PER_KM / LANTERN_KM_PER_UNIT)
                """{"type":"Feature","properties":{"r":$r},"geometry":""" +
                    """{"type":"Point","coordinates":[${place.longitude},${place.latitude}]}}"""
            }
            """{"type":"FeatureCollection","features":[$features]}"""
        }
        .catch { emit(null) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val styleUri: String = mapStyleProvider.styleUri()

    private val _boundarySourceUri = MutableStateFlow(tilesProvider.styleSourceUri())
    val boundarySourceUri: StateFlow<String> = _boundarySourceUri.asStateFlow()

    private val _fogGeoJson = MutableStateFlow(observeFogGeoJson.emptyWorld())
    val fogGeoJson: StateFlow<com.tripex.pose.domain.geo.FogLayers> = _fogGeoJson.asStateFlow()

    init {
        viewModelScope.launch {
            observeFogGeoJson().collect { _fogGeoJson.value = it }
        }
    }

    /**
     * Where the player is, for the marker. Only while someone is watching: the subscription stops
     * [STOP_TIMEOUT_MS] after the map leaves the screen, so this never runs in the background —
     * that is the tracking service's job. Without permission the stream fails; it retries now and
     * then, so granting location later brings the marker without a restart.
     */
    val playerLocation: StateFlow<Pair<Double, Double>?> = locationTracker.locationUpdates()
        .map<DomainLocation, Pair<Double, Double>?> { it.latitude to it.longitude }
        .retryWhen { _, _ ->
            delay(RETRY_MS)
            true
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private companion object {
        val DEFAULT_DOT = androidx.compose.ui.graphics.Color(0xFF4A8B80)
        const val METERS_PER_KM = 1_000.0
        const val LANTERN_KM_PER_UNIT = 40.0
        const val STOP_TIMEOUT_MS = 5_000L
        const val RETRY_MS = 15_000L
    }
}
