package com.tripex.pose.ui.map.host

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.atlas.AdminLevel
import com.tripex.pose.domain.settings.AppLanguage
import com.tripex.pose.domain.geo.atlas.BoundaryFields
import com.tripex.pose.ui.R
import com.tripex.pose.ui.continent.ContinentPalette
import com.tripex.pose.ui.explore.BoundaryTap
import com.tripex.pose.ui.map.PlaceTap
import com.tripex.pose.ui.explore.components.BoundarySurfaceMetrics
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.LocalRevealStyle
import java.util.Locale
import kotlin.math.roundToInt
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import org.maplibre.geojson.Feature

private const val MAP_VIEW_STATE_KEY = "tripail_map_surface_state"
private const val BOUNDARY_SOURCE_ID = "boundaries"
private const val FOG_DENSE_SOURCE = "fog-dense"
private const val FOG_LIGHT_SOURCE = "fog-light"
private const val FOG_CLEAR_SOURCE = "fog-clear"
private const val NIGHT_SHADE = "night-shade"
private const val FOG_LIGHT_FILL = "fog-light-fill"
private const val FOG_DENSE_FILL = "fog-dense-fill"
private const val FOG_FAR_FILL = "fog-far-fill"
private const val FOG_SOFT = "fog-ink-soft"
private const val FOG_WASH = "fog-ink-wash"
private const val FOG_INK = "fog-ink-line"
private const val FOG_DENSE_EDGE = "fog-dense-edge"
private const val FOG_FAR_EDGE = "fog-far-edge"
private const val REVEAL_COVER_SOURCE = "reveal-cover"
private const val REVEAL_COVER_FILL = "reveal-cover-fill"
private const val DISCOVERED_SOURCE = "discovered-places"
private const val DISCOVERED_DOTS = "discovered-dots"
private const val FLIGHTS_SOURCE = "flights"
private const val FLIGHTS_LINE = "flights-line"
private const val FLIGHTS_MAX_ZOOM = 8f

/** Warm lights over discovered towns, only by night (E10). */
private const val LANTERN_SOURCE = "lanterns"
private const val LANTERN_GLOW = "lantern-glow"
private const val LANTERN_CORE = "lantern-core"
private const val LANTERN_GLOW_OPACITY = 0.85f
private const val LANTERN_CORE_OPACITY = 0.95f
private val FOG_LAYERS = arrayOf(
    FOG_LIGHT_FILL, FOG_DENSE_FILL, FOG_FAR_FILL, FOG_SOFT, FOG_WASH, FOG_INK, FOG_DENSE_EDGE, FOG_FAR_EDGE,
    LANTERN_GLOW, LANTERN_CORE, DISCOVERED_DOTS, REVEAL_COVER_FILL, FLIGHTS_LINE,
)

/** The World floor (E7): plain sea under seven coloured continents, nothing else. */
private const val WORLD_OCEAN = "world-ocean"
private const val WORLD_SEAM = "world-seam"
private val WORLD_OCEAN_COLOR = android.graphics.Color.parseColor("#BCE3F7")

/** How far a free floor may zoom out past its own framing before a pinch means "up". */
private const val FREE_FLOOR_SLACK = 0.3

/** A city opens over this long, fastest at the start (ease-out cubic), as in the prototype. */
private const val REVEAL_COVER_NANOS = 1_800_000_000L

/** The cover reaches a little past the city, so its own edge never shows inside the city. */
private const val REVEAL_COVER_OVERSHOOT = 1.03
private const val REVEAL_COVER_SEGMENTS = 48
private const val DISCOVERED_MIN_ZOOM = 5f

/** Below this zoom the wide, soft "far" fog is shown; above [FOG_NEAR_ZOOM] the true shape. */
private const val FOG_FAR_ZOOM = 5.6f
private const val FOG_NEAR_ZOOM = 7f

/** OpenMapTiles settlement layer (OpenFreeMap). Stable across style versions, unlike the layer ids. */
private const val PLACE_SOURCE_LAYER = "place"

private const val PLAYER_SOURCE_ID = "player"
private const val PLAYER_HALO = "player-halo"
private const val PLAYER_PIN = "player-pin"
private const val PLAYER_ICON = "player-marker"
private const val PLAYER_HALO_RADIUS = 16f
private const val PLAYER_HALO_OPACITY = 0.25f
private const val EMPTY_FEATURES = """{"type":"FeatureCollection","features":[]}"""
private const val ADM0_FILL_HIT = "adm0-fill-hit"
private const val ADM0_FILL_SELECTED = "adm0-fill-selected"
private const val ADM0_LINE = "adm0-line"
private const val ADM0_LINE_SELECTED = "adm0-line-selected"
private const val ADM1_FILL_HIT = "adm1-fill-hit"
private const val ADM1_FILL_SELECTED = "adm1-fill-selected"
private const val ADM1_LINE = "adm1-line"
private const val ADM1_LINE_SELECTED = "adm1-line-selected"
private const val ADM0_LIFT_SHADOW = "adm0-lift-shadow"
private const val ADM0_LIFT_LINE_SHADOW = "adm0-lift-line-shadow"
private const val ADM1_LIFT_SHADOW = "adm1-lift-shadow"
private const val ADM1_LIFT_LINE_SHADOW = "adm1-lift-line-shadow"

/*
 * The "lifted" look, only on what was tapped: the picked country, or the picked region together
 * with its country. MapLibre has no real shadow, so each is a dark copy of the shape pushed
 * down-right — a hard one under the area and a soft, blurred one under its outline. Offsets are in
 * screen pixels, so the effect is the same at every zoom. Every other border stays flat.
 */
private val SHADOW_COLOR = android.graphics.Color.BLACK
private val LIFT_SHADOW_OFFSET = arrayOf(4f, 5f)
private const val LIFT_SHADOW_OPACITY = 0.12f
private val LIFT_LINE_SHADOW_OFFSET = arrayOf(1.5f, 2f)
private const val LIFT_LINE_SHADOW_WIDTH = 2.5f
private const val LIFT_LINE_SHADOW_BLUR = 2.5f
private const val LIFT_LINE_SHADOW_OPACITY = 0.3f
/** The rest of a picked region's country, darkened; opaque enough for the shade to register. */
private const val REST_OF_COUNTRY_OPACITY = 0.12f

/** No real feature id equals this, so it is a filter that matches nothing. */
private const val NO_SELECTION = "\u0000none"

private const val MIN_ZOOM = 1.2
private const val MAX_ZOOM = 16.0

/**
 * Area fills must stay genuinely rendered, not hinted at.
 *
 * `queryRenderedFeatures` will not return a feature from a layer that is effectively invisible,
 * so dropping these to 0.02 to keep the parchment pure is what killed every tap on the map. They
 * carry the parchment's own colour, so they read as parchment while remaining hit-testable, and
 * at this opacity the holes underneath stay clearly legible (vision §2).
 */
private const val AREA_FILL_OPACITY = 0.04f

/**
 * Parchment over the countries the player did not pick, at the country level. They stay
 * hit-testable — switching country is still one tap — but visibly step back.
 */
private const val DIMMED_FILL_OPACITY = 0.3f

/** The picked area: opaque enough that its lighter shade of the continent colour reads clearly. */
private const val SELECTED_FILL_OPACITY = 0.14f

private const val LINE_OPACITY = 0.85f
private const val SELECTED_LINE_OPACITY = 1f
private const val SELECTED_LINE_WIDTH = 3f
private const val LINE_WIDTH = 1f

/**
 * Vision §4 forbids black and grey borders and allows translucent white. A constant is used on
 * purpose: a `match` expression that fails to evaluate makes MapLibre fall back to the style
 * spec's default `line-color`, which is pure black — that is where the black borders came from.
 */
private val BORDER_COLOR = android.graphics.Color.WHITE


/**
 * Framing margins live on [CameraRequest]: a share of the viewport's shorter side, never a fixed
 * dp value. That is what makes a flight land identically on Luxembourg and on Brazil — the shape
 * fills the same proportion of the screen whatever its size on the globe.
 */
private const val HIT_SLOP_DP = 6

/** Deliberately unhurried: the country level is the one place the camera moves on its own. */
private const val FLY_DURATION_MS = 1_600

/** Label layers that name an area rather than a settlement — they only add noise here. */
private val AREA_LABEL_MARKERS = listOf(
    "country", "continent", "state", "ocean", "sea", "water", "marine", "boundary",
)

/**
 * The one and only MapLibre instance in the app.
 *
 * It is composed **above** the navigation graph, so moving between the world, a continent, a
 * country and the explore screen never tears the map down: the same surface stays on screen and
 * only its filters change. That is what makes the transitions seamless, and it is also why the
 * camera no longer jumps — previously every destination built a fresh `MapView`, which started at
 * MapLibre's default position somewhere off the coast of Africa.
 *
 * Layer order, bottom to top:
 * 1. the live basemap,
 * 2. the fog in three states — dense paper, a light veil, clear ground — with an inked outer edge,
 * 3. translucent country / region fills and their outlines,
 * 4. the basemap's own place labels.
 */
@Composable
internal fun TripailMapSurface(
    host: MapHostState,
    styleUri: String,
    boundarySourceUri: String,
    onFeatureTap: (BoundaryTap) -> Unit,
    onPlaceTap: (PlaceTap) -> Unit,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    /** A pinch that means "one floor up" (E7). */
    onFloorUp: () -> Unit = {},
    /** Dark map: navy fog, gold ink, discovered ground only slightly dimmed. */
    night: Boolean = false,
    visible: Boolean = true,
    /** `(latitude, longitude)` of the player, or `null` when unknown — then no marker. */
    playerLocation: Pair<Double, Double>? = null,
    /** Network state; coming back online retries a style that failed to load (E12). */
    online: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
    val cartoon = LocalCartoonStyle.current
    val reveal = LocalRevealStyle.current

    val mapView = remember {
        val restored = savedStateRegistryOwner.savedStateRegistry
            .consumeRestoredStateForKey(MAP_VIEW_STATE_KEY)
        // TextureView rather than the default SurfaceView: a SurfaceView ignores alpha, so the
        // map could only be cut in and out, never faded, between the menu and the map levels.
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, options).also { it.onCreate(restored) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val currentOnTap by rememberUpdatedState(onFeatureTap)
    val currentOnPlaceTap by rememberUpdatedState(onPlaceTap)
    val currentOnFloorUp by rememberUpdatedState(onFloorUp)
    val currentScene by rememberUpdatedState(host.renderedScene)
    // Bumped by every camera move; a finished move only locks the zoom if it is still the latest.
    val cameraGeneration = remember { intArrayOf(0) }
    val cameraMoving = remember { booleanArrayOf(false) }

    val oceanArgb = cartoon.oceanBlue.toArgb()
    DisposableEffect(lifecycleOwner, mapView) {
        val registry = savedStateRegistryOwner.savedStateRegistry
        registry.registerSavedStateProvider(MAP_VIEW_STATE_KEY) {
            Bundle().also { mapView.onSaveInstanceState(it) }
        }
        val lowMemory = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() = mapView.onLowMemory()
        }
        context.registerComponentCallbacks(lowMemory)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            registry.unregisterSavedStateProvider(MAP_VIEW_STATE_KEY)
            context.unregisterComponentCallbacks(lowMemory)
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // The camera cannot be framed against a view that has not been measured — `fitBounds` on a
    // zero-sized surface produces a nonsense zoom, which is what made entering a continent land
    // far too far out. Tracking the size lets the pending request apply the moment it is real.
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }
    AndroidView(
        factory = { mapView },
        modifier = modifier.onSizeChanged { surfaceSize = it },
        // Hidden, not removed: an invisible view takes no touches and draws nothing, while the
        // one MapLibre instance and its loaded style survive for the next time it is shown.
        update = { it.visibility = if (visible) View.VISIBLE else View.INVISIBLE },
    )

    // No internet on the way in: MapLibre reports it here. The shell says so in one line, and
    // once the network is back a style that never arrived is asked for again (E12).
    var styleAttempt by remember { mutableIntStateOf(0) }
    DisposableEffect(mapView) {
        val listener = MapView.OnDidFailLoadingMapListener { host.loadFailed = true }
        mapView.addOnDidFailLoadingMapListener(listener)
        onDispose { mapView.removeOnDidFailLoadingMapListener(listener) }
    }
    LaunchedEffect(online) {
        if (online && host.loadFailed) {
            host.loadFailed = false
            if (style == null) styleAttempt++
        }
    }

    // Built once (or again after a failed load). Nothing below rebuilds the style or the layers.
    LaunchedEffect(mapView, styleUri, boundarySourceUri, styleAttempt) {
        if (boundarySourceUri.isEmpty()) return@LaunchedEffect
        mapView.getMapAsync { libreMap ->
            map = libreMap
            libreMap.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                // Drawn by the app instead (`MapAttribution`): MapLibre's logo is not required,
                // and the "i" button hid the text the data licences require to be visible.
                isAttributionEnabled = false
                isLogoEnabled = false
            }
            libreMap.setMinZoomPreference(MIN_ZOOM)
            libreMap.setMaxZoomPreference(MAX_ZOOM)

            val builder = if (styleUri.isNotEmpty()) {
                Style.Builder().fromUri(styleUri)
            } else {
                Style.Builder().fromJson(oceanStyleJson(oceanArgb))
            }
            libreMap.setStyle(builder) { loaded ->
                BoundarySurfaceMetrics.onStyleBuilt()
                applyLabelPolicy(loaded, language)
                addFogLayers(loaded, reveal)
                loaded.addSource(VectorSource(BOUNDARY_SOURCE_ID, boundarySourceUri))
                addBoundaryLayers(loaded, reveal.washColorArgb)
                addPlayerLayers(loaded, context, cartoon.buttonPrimary.toArgb())
                BoundarySurfaceMetrics.onLayersBuilt()
                style = loaded
            }
        }
    }

    // Switching language renames the map in place — no style reload, no camera jump (V3.5.4).
    LaunchedEffect(style, language) {
        val loaded = style ?: return@LaunchedEffect
        applyLabelPolicy(loaded, language)
    }

    // Discovering ground rewrites only the wash geometry.
    LaunchedEffect(style, host.fog, host.fogOverride) {
        val loaded = style ?: return@LaunchedEffect
        // "My story" draws its own frames of the fog instead of the live one (E10).
        val fog = host.fogOverride ?: host.fog ?: return@LaunchedEffect
        loaded.getSourceAs<GeoJsonSource>(FOG_DENSE_SOURCE)?.setGeoJson(fog.dense)
        loaded.getSourceAs<GeoJsonSource>(FOG_LIGHT_SOURCE)?.setGeoJson(fog.light)
        loaded.getSourceAs<GeoJsonSource>(FOG_CLEAR_SOURCE)?.setGeoJson(fog.clear)
    }

    // Discovered cities as small coloured dots.
    LaunchedEffect(style, host.discoveredPlaces) {
        val loaded = style ?: return@LaunchedEffect
        loaded.getSourceAs<GeoJsonSource>(DISCOVERED_SOURCE)
            ?.setGeoJson(host.discoveredPlaces ?: EMPTY_FEATURES)
    }

    LaunchedEffect(style, host.lanterns) {
        val loaded = style ?: return@LaunchedEffect
        loaded.getSourceAs<GeoJsonSource>(LANTERN_SOURCE)?.setGeoJson(host.lanterns ?: EMPTY_FEATURES)
    }

    LaunchedEffect(style, host.flights) {
        val loaded = style ?: return@LaunchedEffect
        loaded.getSourceAs<GeoJsonSource>(FLIGHTS_SOURCE)?.setGeoJson(host.flights ?: EMPTY_FEATURES)
    }

    // A city opening up: the cover's hole grows every frame until the city is clear. Only the
    // cover's ~100 points change per frame; the fog itself is never recomputed for this.
    LaunchedEffect(style) {
        val loaded = style ?: return@LaunchedEffect
        val source = loaded.getSourceAs<GeoJsonSource>(REVEAL_COVER_SOURCE) ?: return@LaunchedEffect
        snapshotFlow { host.covers.isNotEmpty() }.collect { active ->
            if (!active) return@collect
            while (host.covers.isNotEmpty()) {
                val now = withFrameNanos { it }
                source.setGeoJson(revealCoverJson(host.covers, now))
            }
            source.setGeoJson(EMPTY_FEATURES)
        }
    }

    // Lets overlays (the celebration) find a city on screen without owning the map.
    DisposableEffect(map, surfaceSize) {
        val libreMap = map
        host.projector = libreMap?.let { m ->
            { lat: Double, lng: Double ->
                val p = m.projection.toScreenLocation(org.maplibre.android.geometry.LatLng(lat, lng))
                val inside = p.x >= 0 && p.y >= 0 && p.x <= surfaceSize.width && p.y <= surfaceSize.height
                if (inside) androidx.compose.ui.geometry.Offset(p.x, p.y) else null
            }
        }
        onDispose { host.projector = null }
    }

    // Day or night, and the continent's signature in the paper: paint only, never geometry.
    LaunchedEffect(style, night, host.renderedScene.continentId) {
        val loaded = style ?: return@LaunchedEffect
        applyFogPalette(loaded, reveal, night, host.renderedScene.continentId)
    }

    // The player's own position — the one thing on the map that is about them right now.
    LaunchedEffect(style, playerLocation) {
        val loaded = style ?: return@LaunchedEffect
        val json = playerLocation?.let { (lat, lng) ->
            Feature.fromGeometry(org.maplibre.geojson.Point.fromLngLat(lng, lat)).toJson()
        } ?: EMPTY_FEATURES
        loaded.getSourceAs<GeoJsonSource>(PLAYER_SOURCE_ID)?.setGeoJson(json)
    }

    // A scene change is filters and visibility. It never touches the camera.
    LaunchedEffect(style, host.renderedScene) {
        val loaded = style ?: return@LaunchedEffect
        applyScene(loaded, host.renderedScene)
        applyContinentTint(loaded, host.renderedScene)
        BoundarySurfaceMetrics.onFiltersApplied()
    }

    // The camera moves only when something explicitly asked it to, and then exactly once.
    // Keyed on the measured size too, so a request issued before layout is honoured afterwards
    // rather than being applied against a zero-sized viewport and silently consumed.
    LaunchedEffect(map, host.cameraRequest, surfaceSize) {
        val libreMap = map ?: return@LaunchedEffect
        val request = host.cameraRequest ?: return@LaunchedEffect
        val shorterSide = minOf(surfaceSize.width, surfaceSize.height)
        if (shorterSide <= 0) return@LaunchedEffect
        // Unlock first: a fixed floor's zoom range would clip a flight to the next floor.
        val generation = ++cameraGeneration[0]
        cameraMoving[0] = true
        libreMap.setMinZoomPreference(MIN_ZOOM)
        libreMap.setMaxZoomPreference(MAX_ZOOM)
        libreMap.frame(
            bounds = request.bounds,
            paddingPx = (shorterSide * request.paddingFraction).roundToInt(),
            animate = request.animate,
        ) {
            if (cameraGeneration[0] == generation) {
                cameraMoving[0] = false
                // The fence waited for the flight: setting it mid-flight cancels the flight.
                libreMap.applyCameraLimit(host.maxBounds)
                libreMap.lockFloor(currentScene.level)
            }
        }
        host.onCameraApplied(request.token)
    }

    // A floor change without a flight (Back) still sets that floor's zoom rules.
    LaunchedEffect(map, host.renderedScene.level) {
        val libreMap = map ?: return@LaunchedEffect
        if (!cameraMoving[0]) libreMap.lockFloor(host.renderedScene.level)
    }

    // Pinch as a lift (E7): on the fixed floors spread = down where the fingers are, pinch = up.
    DisposableEffect(map) {
        val libreMap = map ?: return@DisposableEffect onDispose { }
        val gesture = FloorGesture()
        var focal = android.graphics.PointF()
        val listener = object : MapLibreMap.OnScaleListener {
            override fun onScaleBegin(detector: org.maplibre.android.gestures.StandardScaleGestureDetector) {
                gesture.begin()
                focal = android.graphics.PointF(detector.focalPoint.x, detector.focalPoint.y)
            }

            override fun onScale(detector: org.maplibre.android.gestures.StandardScaleGestureDetector) {
                gesture.scale(detector.scaleFactor)
            }

            override fun onScaleEnd(detector: org.maplibre.android.gestures.StandardScaleGestureDetector) {
                val level = currentScene.level
                val atWidest = libreMap.cameraPosition.zoom <= libreMap.minZoomLevel + 0.05
                when (gesture.end(lockedFloor = level.isFixedFloor(), atWidest = atWidest)) {
                    FloorGesture.Result.Up -> currentOnFloorUp()
                    FloorGesture.Result.Down -> {
                        val slop = with(density) { HIT_SLOP_DP.dp.toPx() }
                        val box = RectF(focal.x - slop, focal.y - slop, focal.x + slop, focal.y + slop)
                        libreMap.boundaryAt(box, currentScene)?.let { currentOnTap(it) }
                    }
                    FloorGesture.Result.None -> Unit
                }
            }
        }
        libreMap.addOnScaleListener(listener)
        onDispose { libreMap.removeOnScaleListener(listener) }
    }

    // Ready = styled and placed. Until then the map is a blank or misplaced surface, and the
    // shell keeps it faded out and the panels back rather than show that.
    LaunchedEffect(style, host.cameraRequest) {
        if (style != null && host.cameraRequest == null) host.markReady()
    }

    // Keeps the camera on the continent being explored (V3.3.7). Null means the whole world.
    LaunchedEffect(map, host.maxBounds) {
        val libreMap = map ?: return@LaunchedEffect
        // During a flight the fence is applied when the camera arrives (see the camera effect).
        if (!cameraMoving[0]) libreMap.applyCameraLimit(host.maxBounds)
    }

    DisposableEffect(map, style) {
        val libreMap = map ?: return@DisposableEffect onDispose { }
        val slop = with(density) { HIT_SLOP_DP.dp.toPx() }
        val listener = MapLibreMap.OnMapClickListener { point ->
            val screen = libreMap.projection.toScreenLocation(point)
            val box = RectF(screen.x - slop, screen.y - slop, screen.x + slop, screen.y + slop)

            // Settlements win over the area they sit in: a label is a smaller, more deliberate
            // target than the country behind it (V3.3.4).
            // Only settlements on the continent being explored: its countries are the only ones
            // rendered in the hit layer, so no country under the finger means another continent.
            val place = libreMap.placeAt(box)?.takeIf {
                currentScene.continentId == null || libreMap.countryAt(box) != null
            }
            if (place != null) {
                currentOnPlaceTap(place)
                return@OnMapClickListener true
            }
            val tap = libreMap.boundaryAt(box, currentScene)
            if (tap != null) currentOnTap(tap)
            tap != null
        }
        libreMap.addOnMapClickListener(listener)
        onDispose { libreMap.removeOnMapClickListener(listener) }
    }
}

/**
 * Marker layers on top of everything: a soft halo and the pin. Nothing else may draw over the
 * player's position — not the wash, not a label.
 */
private fun addPlayerLayers(style: Style, context: Context, haloColor: Int) {
    val pin = ContextCompat.getDrawable(context, R.drawable.ic_player_marker)
        ?: return
    style.addImage(PLAYER_ICON, pin.toBitmap())
    style.addSource(GeoJsonSource(PLAYER_SOURCE_ID, EMPTY_FEATURES))
    style.addLayer(
        CircleLayer(PLAYER_HALO, PLAYER_SOURCE_ID).withProperties(
            PropertyFactory.circleRadius(PLAYER_HALO_RADIUS),
            PropertyFactory.circleColor(haloColor),
            PropertyFactory.circleOpacity(PLAYER_HALO_OPACITY),
        ),
    )
    style.addLayer(
        SymbolLayer(PLAYER_PIN, PLAYER_SOURCE_ID).withProperties(
            PropertyFactory.iconImage(PLAYER_ICON),
            // The pin's tip marks the spot, not its middle.
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        ),
    )
}

private fun oceanStyleJson(oceanColor: Int): String {
    val hex = String.format(Locale.ROOT, "#%06X", 0xFFFFFF and oceanColor)
    return """
        {"version":8,"name":"tripail-ocean","sources":{},
         "layers":[{"id":"background","type":"background","paint":{"background-color":"$hex"}}]}
    """.trimIndent()
}

/**
 * Points every surviving label layer at the chosen language (V3.5.4).
 *
 * Applied as a **property change on existing layers**, never by reloading the style: a reload
 * drops the camera back to the style's default position and flickers every tile, which is a
 * heavy price for renaming a city.
 *
 * The fallback chain matters as much as the first choice. Not every feature carries every
 * translation, and a label that resolves to nothing renders as an empty string — a nameless
 * city is worse than one named in the wrong language.
 */
private fun applyLabelPolicy(style: Style, language: AppLanguage) {
    val tags = language.mapNameTags
    val localisedName = Expression.coalesce(*tags.map { Expression.get(it) }.toTypedArray())

    for (layer in style.layers) {
        if (layer !is SymbolLayer) continue
        val id = layer.id.lowercase(Locale.ROOT)
        if (AREA_LABEL_MARKERS.any { id.contains(it) }) {
            layer.setProperties(PropertyFactory.visibility(Property.NONE))
        } else if (layer.showsName()) {
            runCatching { layer.setProperties(PropertyFactory.textField(localisedName)) }
        }
    }
}

/**
 * Whether a label layer prints a *name* at all (P3).
 *
 * Road shields print the road number (`ref`), house numbers print `housenumber`. Pointing those
 * at a name left white shields with nothing on them, because a road has no `name:pl`. Only
 * layers whose text already reads a name are renamed; the rest keep their own text.
 */
private fun SymbolLayer.showsName(): Boolean {
    val id = id.lowercase(Locale.ROOT)
    if (NON_NAME_LABEL_MARKERS.any { id.contains(it) }) return false
    val text = runCatching { textField }.getOrNull() ?: return false
    val source = text.expression?.toString()
        ?: text.value?.formattedSections?.joinToString { it.text }
        ?: return false
    return source.contains("name")
}

/** Label layers that print something other than a name: road numbers, house numbers. */
private val NON_NAME_LABEL_MARKERS = listOf("shield", "ref", "housenumber")

/**
 * Where the label block starts: the layer right after the **last** non-symbol layer.
 *
 * Not simply the first symbol layer — OpenFreeMap's Liberty style interleaves a few symbol
 * layers (waterway names) with roads, bridges and buildings drawn after them. Inserting the
 * parchment below the first symbol left those roads painted on top of the fog. `null` means the
 * style ends with a non-symbol layer, so new layers go on top.
 */
private fun labelsStartId(style: Style): String? {
    val layers = style.layers
    val lastNonSymbol = layers.indexOfLast { it !is SymbolLayer }
    return layers.getOrNull(lastNonSymbol + 1)?.id
}

private fun byZoom(vararg stops: Pair<Float, Float>): Expression = Expression.interpolate(
    Expression.linear(),
    Expression.zoom(),
    *stops.map { (zoom, value) -> Expression.stop(zoom, value) }.toTypedArray(),
)

/** Fades a layer in as the camera comes close ([near] = true) or out ([near] = false). */
private fun lodOpacity(value: Float, near: Boolean): Expression =
    if (near) byZoom(FOG_FAR_ZOOM to 0f, FOG_NEAR_ZOOM to value) else byZoom(FOG_FAR_ZOOM to value, FOG_NEAR_ZOOM to 0f)

private fun lod(name: String): Expression = Expression.eq(Expression.get("lod"), Expression.literal(name))

/**
 * The fog, between the basemap and its labels: streets vanish, place names stay readable.
 *
 * Three states — dense paper, a faint veil where the player has been nearby, and clear ground —
 * with the outer border drawn like ink soaking into paper. The border between clear ground and
 * the veil has **no line at all**, only a soft gradient: a visible edge there was the one thing
 * that bothered most in the prototype.
 *
 * Zoomed out, the true shape (hair-thin on a country view) cross-fades into a much wider one.
 */
private fun addFogLayers(style: Style, reveal: com.tripex.pose.ui.theme.RevealStyle) {
    if (style.getSource(FOG_DENSE_SOURCE) != null) return
    for (id in arrayOf(FOG_DENSE_SOURCE, FOG_LIGHT_SOURCE, FOG_CLEAR_SOURCE)) {
        style.addSource(GeoJsonSource(id, EMPTY_FEATURES))
    }
    val paper = reveal.paperDay
    val layers = listOf(
        BackgroundLayer(NIGHT_SHADE).withProperties(
            PropertyFactory.backgroundColor(reveal.nightShade),
            PropertyFactory.backgroundOpacity(0f),
        ),
        FillLayer(FOG_LIGHT_FILL, FOG_LIGHT_SOURCE).withProperties(
            PropertyFactory.fillColor(paper),
            PropertyFactory.fillOpacity(lodOpacity(reveal.lightOpacity, near = true)),
        ),
        FillLayer(FOG_DENSE_FILL, FOG_DENSE_SOURCE).withFilter(lod("near")).withProperties(
            PropertyFactory.fillColor(paper),
            PropertyFactory.fillOpacity(lodOpacity(reveal.denseOpacity, near = true)),
        ),
        FillLayer(FOG_FAR_FILL, FOG_DENSE_SOURCE).withFilter(lod("far")).withProperties(
            PropertyFactory.fillColor(paper),
            PropertyFactory.fillOpacity(lodOpacity(reveal.denseOpacity, near = false)),
        ),
        // Clear ground melts into the veil: a blurred band of paper at the veil's own strength.
        LineLayer(FOG_SOFT, FOG_CLEAR_SOURCE).withProperties(
            PropertyFactory.lineColor(paper),
            PropertyFactory.lineOpacity(lodOpacity(reveal.lightOpacity, near = true)),
            PropertyFactory.lineWidth(byZoom(6f to 6f, 12f to 26f)),
            PropertyFactory.lineBlur(byZoom(6f to 5f, 12f to 22f)),
        ),
        LineLayer(FOG_WASH, FOG_DENSE_SOURCE).withFilter(lod("near")).withProperties(
            PropertyFactory.lineColor(reveal.inkWashDay),
            PropertyFactory.lineOpacity(lodOpacity(0.25f, near = true)),
            PropertyFactory.lineWidth(byZoom(6f to 2f, 12f to 7f)),
            PropertyFactory.lineBlur(byZoom(6f to 1.5f, 12f to 5f)),
        ),
        LineLayer(FOG_INK, FOG_DENSE_SOURCE).withFilter(lod("near")).withProperties(
            PropertyFactory.lineColor(reveal.inkDay),
            PropertyFactory.lineOpacity(lodOpacity(0.6f, near = true)),
            PropertyFactory.lineWidth(byZoom(6f to 0.6f, 12f to 1.4f)),
            PropertyFactory.lineBlur(0.4f),
        ),
        LineLayer(FOG_DENSE_EDGE, FOG_DENSE_SOURCE).withFilter(lod("near")).withProperties(
            PropertyFactory.lineColor(paper),
            PropertyFactory.lineOpacity(lodOpacity(0.6f, near = true)),
            PropertyFactory.lineWidth(byZoom(6f to 3f, 12f to 16f)),
            PropertyFactory.lineBlur(byZoom(6f to 3f, 12f to 14f)),
        ),
        LineLayer(FOG_FAR_EDGE, FOG_DENSE_SOURCE).withFilter(lod("far")).withProperties(
            PropertyFactory.lineColor(paper),
            PropertyFactory.lineOpacity(lodOpacity(0.7f, near = false)),
            PropertyFactory.lineWidth(byZoom(2f to 4f, 6f to 14f)),
            PropertyFactory.lineBlur(byZoom(2f to 4f, 6f to 14f)),
        ),
        // Lanterns: a soft glow whose size follows the town's, and a warm bright core. Both
        // start invisible; the night palette switches them on.
        CircleLayer(LANTERN_GLOW, LANTERN_SOURCE).withProperties(
            PropertyFactory.circleColor("#FFB84D"),
            PropertyFactory.circleBlur(1f),
            PropertyFactory.circleOpacity(0f),
            PropertyFactory.circleRadius(
                Expression.interpolate(
                    Expression.exponential(2f),
                    Expression.zoom(),
                    // P8: ~60 % of the town's own radius. At a seventh of it (the E10 values) the
                    // blurred glow all but vanished once the camera came close.
                    Expression.stop(6f, Expression.product(Expression.get("r"), Expression.literal(16f))),
                    Expression.stop(12f, Expression.product(Expression.get("r"), Expression.literal(1024f))),
                ),
            ),
        ),
        CircleLayer(LANTERN_CORE, LANTERN_SOURCE).withProperties(
            PropertyFactory.circleColor("#FFE3A3"),
            PropertyFactory.circleBlur(0.6f),
            PropertyFactory.circleOpacity(0f),
            PropertyFactory.circleRadius(byZoom(6f to 4f, 12f to 10f, 15f to 14f)),
        ),
        // A discovered city: a small dot in its continent's colour, ringed in white.
        CircleLayer(DISCOVERED_DOTS, DISCOVERED_SOURCE).withProperties(
            PropertyFactory.circleRadius(5f),
            PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
            PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
            PropertyFactory.circleStrokeWidth(2f),
        ).also { it.minZoom = DISCOVERED_MIN_ZOOM },
        // The fog laid back over a city for the moment it takes to open up.
        FillLayer(REVEAL_COVER_FILL, REVEAL_COVER_SOURCE).withProperties(
            PropertyFactory.fillColor(paper),
            PropertyFactory.fillOpacity(reveal.denseOpacity),
            PropertyFactory.fillAntialias(true),
        ),
        // A flight: a dashed ink line over the fog, only from far away.
        LineLayer(FLIGHTS_LINE, FLIGHTS_SOURCE).withProperties(
            PropertyFactory.lineColor(reveal.inkDay),
            PropertyFactory.lineWidth(1.5f),
            PropertyFactory.lineOpacity(0.8f),
            PropertyFactory.lineDasharray(arrayOf(2f, 3f)),
        ).also { it.maxZoom = FLIGHTS_MAX_ZOOM },
    )
    style.addSource(GeoJsonSource(FLIGHTS_SOURCE, EMPTY_FEATURES))
    style.addSource(GeoJsonSource(DISCOVERED_SOURCE, EMPTY_FEATURES))
    style.addSource(GeoJsonSource(LANTERN_SOURCE, EMPTY_FEATURES))
    style.addSource(GeoJsonSource(REVEAL_COVER_SOURCE, EMPTY_FEATURES))
    val firstSymbol = labelsStartId(style)
    for (layer in layers) {
        if (firstSymbol != null) style.addLayerBelow(layer, firstSymbol) else style.addLayer(layer)
    }
}

/**
 * Recolours the fog for day or night and mixes in a little of the continent's colour.
 *
 * No texture: a `fill-pattern` on these layers made MapLibre Android skip the fill entirely, so the
 * fog is a flat colour. Real paper is the shader's job (E13).
 */
private fun applyFogPalette(
    style: Style,
    reveal: com.tripex.pose.ui.theme.RevealStyle,
    night: Boolean,
    continentId: String?,
) {
    val continent = continentId?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }
    val base = reveal.paper(night)
    val paper = if (continent == null || continent == ContinentId.Antarctica) {
        base
    } else {
        androidx.core.graphics.ColorUtils.blendARGB(base, ContinentPalette.fill(continent).toArgb(), reveal.continentTint)
    }
    (style.getLayer(NIGHT_SHADE) as? BackgroundLayer)
        ?.setProperties(PropertyFactory.backgroundOpacity(if (night) reveal.nightShadeOpacity else 0f))
    for (id in arrayOf(FOG_DENSE_FILL, FOG_FAR_FILL, FOG_LIGHT_FILL, REVEAL_COVER_FILL)) {
        (style.getLayer(id) as? FillLayer)?.setProperties(PropertyFactory.fillColor(paper))
    }
    for (id in arrayOf(FOG_SOFT, FOG_DENSE_EDGE, FOG_FAR_EDGE)) {
        (style.getLayer(id) as? LineLayer)?.setProperties(PropertyFactory.lineColor(paper))
    }
    // P1: against the navy the veil and the soft band read far stronger than by day, and the
    // gold edge of the fog all but disappeared. A fainter veil, a thicker brighter edge.
    val veil = reveal.lightOpacity(night)
    (style.getLayer(FOG_LIGHT_FILL) as? FillLayer)
        ?.setProperties(PropertyFactory.fillOpacity(lodOpacity(veil, near = true)))
    (style.getLayer(FOG_SOFT) as? LineLayer)
        ?.setProperties(PropertyFactory.lineOpacity(lodOpacity(veil, near = true)))
    (style.getLayer(FOG_INK) as? LineLayer)?.setProperties(
        PropertyFactory.lineColor(reveal.ink(night)),
        PropertyFactory.lineOpacity(lodOpacity(if (night) 0.95f else 0.6f, near = true)),
        PropertyFactory.lineWidth(if (night) byZoom(6f to 1.3f, 12f to 2.8f) else byZoom(6f to 0.6f, 12f to 1.4f)),
    )
    (style.getLayer(FLIGHTS_LINE) as? LineLayer)?.setProperties(PropertyFactory.lineColor(reveal.ink(night)))
    (style.getLayer(FOG_WASH) as? LineLayer)?.setProperties(
        PropertyFactory.lineColor(reveal.inkWash(night)),
        PropertyFactory.lineOpacity(lodOpacity(if (night) 0.45f else 0.25f, near = true)),
    )
    // Lanterns are a night thing: by day the layers exist but draw nothing.
    (style.getLayer(LANTERN_GLOW) as? CircleLayer)
        ?.setProperties(PropertyFactory.circleOpacity(if (night) LANTERN_GLOW_OPACITY else 0f))
    (style.getLayer(LANTERN_CORE) as? CircleLayer)
        ?.setProperties(PropertyFactory.circleOpacity(if (night) LANTERN_CORE_OPACITY else 0f))
}

/**
 * Every city being uncovered as a ring: the outer edge just past the city, the hole growing from
 * nothing to the whole city. Finished covers are dropped from [covers].
 */
private fun revealCoverJson(covers: MutableList<RevealCover>, nowNanos: Long): String {
    val features = StringBuilder()
    val iterator = covers.listIterator()
    while (iterator.hasNext()) {
        val cover = iterator.next()
        if (cover.startNanos < 0) cover.startNanos = nowNanos
        val t = ((nowNanos - cover.startNanos).toDouble() / REVEAL_COVER_NANOS).coerceIn(0.0, 1.0)
        if (t >= 1.0) {
            iterator.remove()
            continue
        }
        val eased = 1.0 - (1.0 - t) * (1.0 - t) * (1.0 - t)
        val outer = com.tripex.pose.domain.geo.GeoCircle.ring(
            cover.lat, cover.lng, cover.radiusMeters * REVEAL_COVER_OVERSHOOT, REVEAL_COVER_SEGMENTS,
        )
        val holeRadius = cover.radiusMeters * eased
        val rings = buildList {
            add(outer)
            // A hole is wound the other way round than its polygon.
            if (holeRadius > 1.0) {
                add(
                    com.tripex.pose.domain.geo.GeoCircle.ring(
                        cover.lat, cover.lng, holeRadius, REVEAL_COVER_SEGMENTS,
                    ).reversed(),
                )
            }
        }
        if (features.isNotEmpty()) features.append(',')
        features.append("""{"type":"Feature","properties":{},"geometry":{"type":"Polygon","coordinates":[""")
        rings.forEachIndexed { i, ring ->
            if (i > 0) features.append(',')
            features.append('[')
            ring.forEachIndexed { j, (lng, lat) ->
                if (j > 0) features.append(',')
                features.append('[').append(lng).append(',').append(lat).append(']')
            }
            features.append(']')
        }
        features.append("]}}")
    }
    return """{"type":"FeatureCollection","features":[$features]}"""
}

/**
 * Country fills are coloured **by continent**, straight from the tiles, with a `match` expression.
 * That is what lets the world level look like a continent map without a second renderer.
 */
private fun addBoundaryLayers(style: Style, parchmentColor: Int) {
    // Everything here goes *below* the first symbol layer, so place labels always render on top
    // of borders. Adding them at the top of the stack let white country outlines cut straight
    // through city names.
    val firstSymbolId = labelsStartId(style)

    fun add(layer: Layer) {
        if (firstSymbolId != null) style.addLayerBelow(layer, firstSymbolId) else style.addLayer(layer)
    }

    // World floor only: plain sea over the whole basemap, under the continent fills.
    add(
        BackgroundLayer(WORLD_OCEAN).withProperties(
            PropertyFactory.backgroundColor(WORLD_OCEAN_COLOR),
            PropertyFactory.visibility(Property.NONE),
        ),
    )

    fun areaFill(id: String, layerName: String, color: Int, opacity: Float) =
        FillLayer(id, BOUNDARY_SOURCE_ID).withSourceLayer(layerName).withProperties(
            PropertyFactory.fillColor(color),
            PropertyFactory.fillOpacity(opacity),
            PropertyFactory.fillAntialias(true),
        )

    fun border(id: String, layerName: String, width: Float, opacity: Float) =
        LineLayer(id, BOUNDARY_SOURCE_ID).withSourceLayer(layerName).withProperties(
            PropertyFactory.lineColor(BORDER_COLOR),
            PropertyFactory.lineWidth(width),
            PropertyFactory.lineOpacity(opacity),
        )

    val adm0 = BoundaryFields.LAYER_ADM0
    val adm1 = BoundaryFields.LAYER_ADM1

    fun liftShadow(id: String, layerName: String) =
        FillLayer(id, BOUNDARY_SOURCE_ID).withSourceLayer(layerName).withProperties(
            PropertyFactory.fillColor(SHADOW_COLOR),
            PropertyFactory.fillOpacity(LIFT_SHADOW_OPACITY),
            PropertyFactory.fillTranslate(LIFT_SHADOW_OFFSET),
        )

    fun liftLineShadow(id: String, layerName: String) =
        LineLayer(id, BOUNDARY_SOURCE_ID).withSourceLayer(layerName).withProperties(
            PropertyFactory.lineColor(SHADOW_COLOR),
            PropertyFactory.lineWidth(LIFT_LINE_SHADOW_WIDTH),
            PropertyFactory.lineBlur(LIFT_LINE_SHADOW_BLUR),
            PropertyFactory.lineOpacity(LIFT_LINE_SHADOW_OPACITY),
            PropertyFactory.lineTranslate(LIFT_LINE_SHADOW_OFFSET),
        )

    add(areaFill(ADM0_FILL_HIT, adm0, parchmentColor, AREA_FILL_OPACITY))
    // World floor only: each country outlined in its own continent colour, which closes the
    // hairline gaps between neighbours so a continent reads as one shape.
    add(
        LineLayer(WORLD_SEAM, BOUNDARY_SOURCE_ID).withSourceLayer(adm0).withProperties(
            PropertyFactory.lineColor(continentColors()),
            PropertyFactory.lineWidth(1.2f),
            PropertyFactory.visibility(Property.NONE),
        ),
    )
    add(liftShadow(ADM0_LIFT_SHADOW, adm0))
    add(areaFill(ADM0_FILL_SELECTED, adm0, BORDER_COLOR, SELECTED_FILL_OPACITY))
    add(liftLineShadow(ADM0_LIFT_LINE_SHADOW, adm0))
    add(border(ADM0_LINE, adm0, LINE_WIDTH, LINE_OPACITY))
    add(border(ADM0_LINE_SELECTED, adm0, SELECTED_LINE_WIDTH, SELECTED_LINE_OPACITY))

    add(areaFill(ADM1_FILL_HIT, adm1, parchmentColor, AREA_FILL_OPACITY))
    add(liftShadow(ADM1_LIFT_SHADOW, adm1))
    add(areaFill(ADM1_FILL_SELECTED, adm1, BORDER_COLOR, SELECTED_FILL_OPACITY))
    add(liftLineShadow(ADM1_LIFT_LINE_SHADOW, adm1))
    add(border(ADM1_LINE, adm1, LINE_WIDTH, LINE_OPACITY))
    add(border(ADM1_LINE_SELECTED, adm1, SELECTED_LINE_WIDTH, SELECTED_LINE_OPACITY))
}

/**
 * The only thing a scene change is allowed to do. It never touches the camera — at every level
 * but the country one the view is the player's, and even there the flight is issued separately.
 */
private fun applyScene(style: Style, scene: MapScene) {
    applyWorldFloor(style, scene.level == MapLevel.World)
    if (scene.level == MapLevel.World) return
    val adm0Id = Expression.get(BoundaryFields.ADM0_ID)
    val adm1Id = Expression.get(BoundaryFields.ADM1_ID)
    val sentinel = Expression.literal(NO_SELECTION)
    val selected = Expression.literal(scene.selectedId ?: NO_SELECTION)

    val inContinent = scene.continentId?.let {
        Expression.eq(Expression.get(BoundaryFields.ADM0_CONTINENT), Expression.literal(it))
    } ?: Expression.neq(adm0Id, sentinel)

    style.filter(ADM0_FILL_HIT, inContinent)
    style.filter(ADM0_LINE, inContinent)
    style.opacity(
        ADM0_FILL_HIT,
        if (scene.dimsOtherCountries) DIMMED_FILL_OPACITY else AREA_FILL_OPACITY,
    )
    style.filter(ADM0_FILL_SELECTED, Expression.all(inContinent, Expression.eq(adm0Id, selected)))
    style.filter(ADM0_LINE_SELECTED, Expression.all(inContinent, Expression.eq(adm0Id, selected)))

    // Lifted: the picked country — or, once a region is picked, the country it belongs to.
    val liftedCountry = Expression.literal(
        (if (scene.level == MapLevel.Region) scene.countryIso2 else scene.selectedId) ?: NO_SELECTION,
    )
    style.filter(ADM0_LIFT_SHADOW, Expression.all(inContinent, Expression.eq(adm0Id, liftedCountry)))
    style.filter(ADM0_LIFT_LINE_SHADOW, Expression.all(inContinent, Expression.eq(adm0Id, liftedCountry)))

    val regionCountry = scene.countryIso2
    if (scene.showsRegionContext && regionCountry != null) {
        val inCountry = Expression.eq(
            Expression.get(BoundaryFields.ADM1_COUNTRY),
            Expression.literal(regionCountry),
        )
        style.filter(ADM1_FILL_HIT, inCountry)
        style.filter(ADM1_LINE, inCountry)
        style.filter(ADM1_FILL_SELECTED, Expression.all(inCountry, Expression.eq(adm1Id, selected)))
        style.filter(ADM1_LINE_SELECTED, Expression.all(inCountry, Expression.eq(adm1Id, selected)))
        style.filter(ADM1_LIFT_SHADOW, Expression.all(inCountry, Expression.eq(adm1Id, selected)))
        style.filter(ADM1_LIFT_LINE_SHADOW, Expression.all(inCountry, Expression.eq(adm1Id, selected)))
        style.show(ADM1_LINE)
        // Region fills stay on at the country level as well, so a region can be tapped without
        // first pressing anything (V3.3.2). `boundaryAt` queries them before the countries and
        // falls through, which is what keeps the neighbouring country reachable (V3.3.3).
        if (scene.showsRegions) {
            style.show(ADM1_FILL_HIT, ADM1_LIFT_SHADOW, ADM1_FILL_SELECTED, ADM1_LIFT_LINE_SHADOW, ADM1_LINE_SELECTED)
        } else {
            style.hide(ADM1_FILL_HIT, ADM1_LIFT_SHADOW, ADM1_FILL_SELECTED, ADM1_LIFT_LINE_SHADOW, ADM1_LINE_SELECTED)
        }
    } else {
        style.hide(
            ADM1_FILL_HIT, ADM1_LIFT_SHADOW, ADM1_FILL_SELECTED,
            ADM1_LIFT_LINE_SHADOW, ADM1_LINE, ADM1_LINE_SELECTED,
        )
    }

    // Country borders stay visible even while exploring — vision §2 keeps them on the parchment.
    style.show(
        ADM0_FILL_HIT, ADM0_LIFT_SHADOW, ADM0_FILL_SELECTED, ADM0_LIFT_LINE_SHADOW, ADM0_LINE,
        ADM0_LINE_SELECTED,
    )
}

/**
 * Re-tints the map to the continent being explored (vision §2).
 *
 * Paint values only — no source reload and no layer rebuild, so this stays as cheap as a filter
 * change and cannot reintroduce the tile flicker.
 */
private fun applyContinentTint(style: Style, scene: MapScene) {
    if (scene.level == MapLevel.World) {
        (style.getLayer(ADM0_FILL_HIT) as? FillLayer)?.setProperties(
            PropertyFactory.fillColor(continentColors()),
            PropertyFactory.fillOpacity(1f),
        )
        return
    }
    val id = scene.continentId?.let { runCatching { ContinentId.valueOf(it) }.getOrNull() }
    val tints = ContinentPalette.mapTints(id)

    (style.getLayer(ADM0_FILL_HIT) as? FillLayer)
        ?.setProperties(PropertyFactory.fillColor(tints.land.toArgb()))
    // A picked region stands out twice: lighter itself, and the rest of its country darker.
    val regionPicked = scene.level == MapLevel.Region && scene.selectedId != null
    // The picked region itself is left out of the shade, so its lighter colour is not muddied by
    // the darker one showing through underneath.
    val hitColor = if (regionPicked) {
        Expression.switchCase(
            Expression.eq(Expression.get(BoundaryFields.ADM1_ID), Expression.literal(scene.selectedId.orEmpty())),
            Expression.color(tints.land.toArgb()),
            Expression.color(tints.restOfCountry.toArgb()),
        )
    } else {
        Expression.color(tints.land.toArgb())
    }
    (style.getLayer(ADM1_FILL_HIT) as? FillLayer)?.setProperties(
        PropertyFactory.fillColor(hitColor),
        PropertyFactory.fillOpacity(if (regionPicked) REST_OF_COUNTRY_OPACITY else AREA_FILL_OPACITY),
    )

    val highlight = tints.selected.toArgb()
    (style.getLayer(ADM0_FILL_SELECTED) as? FillLayer)
        ?.setProperties(PropertyFactory.fillColor(highlight))
    (style.getLayer(ADM1_FILL_SELECTED) as? FillLayer)
        ?.setProperties(PropertyFactory.fillColor(highlight))
}

/** Each country in its continent's full colour (vision §4) — the World floor's only paint. */
private fun continentColors(): Expression = Expression.match(
    Expression.get(BoundaryFields.ADM0_CONTINENT),
    Expression.color(ContinentPalette.fill(ContinentId.Antarctica).toArgb()),
    *ContinentId.entries.map {
        Expression.stop(it.name, Expression.color(ContinentPalette.fill(it).toArgb()))
    }.toTypedArray(),
)

/**
 * The World floor (E7): seven coloured shapes on a plain sea — no fog, no borders, no labels.
 * Leaving it brings back exactly what the label policy allows, nothing more.
 */
private fun applyWorldFloor(style: Style, world: Boolean) {
    if (world) {
        style.show(WORLD_OCEAN, WORLD_SEAM, ADM0_FILL_HIT)
        style.hide(
            ADM0_LINE, ADM0_LINE_SELECTED, ADM0_FILL_SELECTED, ADM0_LIFT_SHADOW, ADM0_LIFT_LINE_SHADOW,
            ADM1_FILL_HIT, ADM1_LIFT_SHADOW, ADM1_FILL_SELECTED, ADM1_LIFT_LINE_SHADOW, ADM1_LINE, ADM1_LINE_SELECTED,
            NIGHT_SHADE, PLAYER_HALO, PLAYER_PIN, *FOG_LAYERS,
        )
        style.filter(ADM0_FILL_HIT, Expression.neq(Expression.get(BoundaryFields.ADM0_ID), Expression.literal(NO_SELECTION)))
    } else {
        style.hide(WORLD_OCEAN, WORLD_SEAM)
        style.show(NIGHT_SHADE, PLAYER_HALO, PLAYER_PIN, *FOG_LAYERS)
    }
    setLabelsHidden(style, world)
}

/** Hides every label for the World floor; afterwards restores only those the policy keeps. */
private fun setLabelsHidden(style: Style, hidden: Boolean) {
    for (layer in style.layers) {
        if (layer !is SymbolLayer || layer.id == PLAYER_PIN) continue
        val id = layer.id.lowercase(Locale.ROOT)
        if (AREA_LABEL_MARKERS.any { id.contains(it) }) continue
        layer.setProperties(PropertyFactory.visibility(if (hidden) Property.NONE else Property.VISIBLE))
    }
}

private fun MapLibreMap.applyCameraLimit(limit: GeoBounds?) {
    runCatching {
        setLatLngBoundsForCameraTarget(
            limit?.let {
                LatLngBounds.from(
                    it.north.coerceAtMost(MAX_LATITUDE),
                    it.east.coerceAtMost(MAX_LONGITUDE),
                    it.south.coerceAtLeast(-MAX_LATITUDE),
                    it.west.coerceAtLeast(-MAX_LONGITUDE),
                )
            },
        )
    }
}

private fun MapLevel.isFixedFloor(): Boolean = this == MapLevel.World || this == MapLevel.Continent

/**
 * The zoom rules of a floor (E7): World and Continent stay exactly where they were framed — a
 * pinch there is a request to change floor, read by [FloorGesture]. Country and below zoom freely,
 * but not much further out than their own framing.
 */
private fun MapLibreMap.lockFloor(level: MapLevel) {
    val zoom = cameraPosition.zoom
    if (level.isFixedFloor()) {
        setMinZoomPreference(zoom)
        setMaxZoomPreference(zoom)
        uiSettings.isDoubleTapGesturesEnabled = false
    } else {
        setMinZoomPreference((zoom - FREE_FLOOR_SLACK).coerceAtLeast(MIN_ZOOM))
        setMaxZoomPreference(MAX_ZOOM)
        uiSettings.isDoubleTapGesturesEnabled = true
    }
}

private fun Style.filter(layerId: String, expression: Expression) {
    when (val layer = getLayer(layerId)) {
        is FillLayer -> layer.setFilter(expression)
        is LineLayer -> layer.setFilter(expression)
        else -> Unit
    }
}

private fun Style.opacity(layerId: String, value: Float) {
    (getLayer(layerId) as? FillLayer)?.setProperties(PropertyFactory.fillOpacity(value))
}

private fun Style.visible(layerId: String, visible: Boolean) {
    getLayer(layerId)?.setProperties(
        PropertyFactory.visibility(if (visible) Property.VISIBLE else Property.NONE),
    )
}

private fun Style.hide(vararg ids: String) = ids.forEach { visible(it, false) }

private fun Style.show(vararg ids: String) = ids.forEach { visible(it, true) }

/** The project's only hit-test against rendered tiles — a pointer, never a geometry source. */
/**
 * Resolves a tap to the **narrowest** thing under the finger (V3.3.2, V3.3.3).
 *
 * Regions are queried first, then countries. That order is the whole behaviour: inside the open
 * country a region wins, and anywhere else the query falls through to the country underneath —
 * so the neighbour across the border is always one tap away, even while a region is selected.
 * The old code picked a single layer set from a mode flag, which is why it could only ever offer
 * one of the two.
 */
private fun MapLibreMap.boundaryAt(box: RectF, scene: MapScene): BoundaryTap? {
    if (scene.showsRegions) {
        regionAt(box)?.let { return it }
    }
    return countryAt(box)
}

private fun MapLibreMap.regionAt(box: RectF): BoundaryTap? {
    val feature = queryRenderedFeatures(box, ADM1_FILL_HIT, ADM1_FILL_SELECTED).firstOrNull()
        ?: return null
    val id = feature.str(BoundaryFields.ADM1_ID) ?: return null
    return BoundaryTap(
        featureId = id,
        name = feature.str(BoundaryFields.ADM1_NAME_PL) ?: feature.str(BoundaryFields.ADM1_NAME) ?: id,
        level = AdminLevel.Adm1,
        countryIso2 = feature.str(BoundaryFields.ADM1_COUNTRY),
    )
}

private fun MapLibreMap.countryAt(box: RectF): BoundaryTap? {
    val feature = queryRenderedFeatures(box, ADM0_FILL_HIT, ADM0_FILL_SELECTED).firstOrNull()
        ?: return null
    val id = feature.str(BoundaryFields.ADM0_ID) ?: return null
    return BoundaryTap(
        featureId = id,
        name = feature.str(BoundaryFields.ADM0_NAME_PL) ?: feature.str(BoundaryFields.ADM0_NAME) ?: id,
        level = AdminLevel.Adm0,
        countryIso2 = id,
        continentId = feature.str(BoundaryFields.ADM0_CONTINENT),
    )
}

/**
 * A settlement label or icon under the finger (V3.3.4).
 *
 * The basemap's own `place` source-layer is queried, not our boundary tiles — which is why the
 * layers are found by their **source layer** rather than by id. The style's layer ids are not a
 * stable contract and have changed between style versions; `place` is.
 */
private fun MapLibreMap.placeAt(box: RectF): PlaceTap? {
    val style = style ?: return null
    val placeLayers = style.layers
        .filterIsInstance<SymbolLayer>()
        .filter { it.sourceLayer == PLACE_SOURCE_LAYER }
        .map { it.id }
    if (placeLayers.isEmpty()) return null

    val feature = queryRenderedFeatures(box, *placeLayers.toTypedArray()).firstOrNull() ?: return null
    val name = feature.str("name:pl")
        ?: feature.str("name:en")
        ?: feature.str("name")
        ?: return null
    val point = feature.geometry() as? org.maplibre.geojson.Point ?: return null

    return PlaceTap(
        name = name,
        latitude = point.latitude(),
        longitude = point.longitude(),
        // `class` is the OpenMapTiles categorisation: city, town, village, suburb…
        placeClass = feature.str("class"),
    )
}

private fun Feature.str(key: String): String? =
    runCatching { getStringProperty(key) }.getOrNull()?.takeIf { it.isNotBlank() }

/**
 * Frames [bounds]; an antimeridian-spanning box is skipped rather than crashing MapLibre.
 * [onDone] runs once the camera has arrived (or was interrupted, or nothing moved).
 */
private fun MapLibreMap.frame(bounds: GeoBounds, paddingPx: Int, animate: Boolean, onDone: () -> Unit = {}) {
    if (bounds.east <= bounds.west || bounds.north <= bounds.south) return onDone()
    val latLng = runCatching {
        LatLngBounds.from(
            bounds.north.coerceAtMost(MAX_LATITUDE),
            bounds.east,
            bounds.south.coerceAtLeast(-MAX_LATITUDE),
            bounds.west,
        )
    }.getOrNull() ?: return onDone()
    val update = CameraUpdateFactory.newLatLngBounds(latLng, paddingPx)
    runCatching {
        // `animateCamera` eases in and out; `easeCamera` moves at a constant rate and reads as a
        // lurch at this duration.
        if (animate) {
            animateCamera(
                update,
                FLY_DURATION_MS,
                object : MapLibreMap.CancelableCallback {
                    override fun onFinish() = onDone()

                    override fun onCancel() = onDone()
                },
            )
        } else {
            moveCamera(update)
            onDone()
        }
    }.onFailure { onDone() }
}

private const val MAX_LATITUDE = 85.0
private const val MAX_LONGITUDE = 180.0
