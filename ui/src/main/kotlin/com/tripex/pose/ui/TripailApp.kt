package com.tripex.pose.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tripex.pose.ui.explore.AreaLabels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tripex.pose.domain.discovery.DiscoveryEvent
import com.tripex.pose.domain.settings.AppLanguage
import android.content.pm.PackageManager
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.ui.celebration.CelebrationQueue
import com.tripex.pose.ui.travel.TravelControls
import com.tripex.pose.ui.travel.TravelViewModel
import com.tripex.pose.ui.celebration.DiscoveryCelebration
import com.tripex.pose.domain.usecase.RevealTarget
import com.tripex.pose.ui.components.PanelMotion
import com.tripex.pose.ui.continent.ContinentPalette
import com.tripex.pose.ui.map.host.BottomPanel
import com.tripex.pose.ui.map.host.MapAttribution
import com.tripex.pose.ui.map.host.MapAttributionHeight
import com.tripex.pose.ui.map.host.MapHostState
import com.tripex.pose.ui.map.host.MapHostViewModel
import com.tripex.pose.ui.map.host.TripailMapSurface
import com.tripex.pose.ui.map.components.PlaceDetailSheet
import com.tripex.pose.ui.map.components.SearchSuggestions
import com.tripex.pose.ui.navigation.Continent
import com.tripex.pose.ui.navigation.Country
import com.tripex.pose.ui.history.HistoryOverlay
import com.tripex.pose.ui.history.HistoryPlaybackViewModel
import com.tripex.pose.ui.importer.ImportHintCard
import com.tripex.pose.ui.nearby.NearbyRequest
import com.tripex.pose.ui.nearby.NearbySheet
import com.tripex.pose.ui.nearby.NearbyViewModel
import com.tripex.pose.ui.map.components.PlaceNoteViewModel
import androidx.compose.ui.res.stringResource
import com.tripex.pose.ui.importer.ImportHintViewModel
import com.tripex.pose.ui.navigation.Import
import com.tripex.pose.ui.navigation.MapView
import com.tripex.pose.ui.navigation.Passport
import com.tripex.pose.ui.navigation.Region
import com.tripex.pose.ui.navigation.Settings
import com.tripex.pose.ui.navigation.TripailNavHost
import com.tripex.pose.ui.navigation.World
import com.tripex.pose.ui.navigation.countryRoute
import com.tripex.pose.ui.search.SearchContract
import com.tripex.pose.ui.search.SearchViewModel
import com.tripex.pose.ui.settings.LanguageViewModel
import com.tripex.pose.ui.settings.ProvideAppLanguage
import com.tripex.pose.ui.shell.chrome.AppChromeState
import com.tripex.pose.ui.shell.chrome.TripailSideActions
import com.tripex.pose.ui.shell.chrome.TripailTopBar
import com.tripex.pose.ui.theme.CartoonStyle
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.night
import com.tripex.pose.domain.settings.NightMode
import com.tripex.pose.ui.celebration.DiscoverySound
import com.tripex.pose.ui.celebration.Haptics
import com.tripex.pose.ui.settings.AppSettingsViewModel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.tripex.pose.ui.map.host.rememberIsOnline

/**
 * Composition root.
 *
 * Three things live here, above the navigation graph, because all three must outlive every
 * transition and behave identically on every level:
 *
 * - the **map surface**, so the camera survives moving between levels,
 * - the **top bar**, so back, search, settings and the passport never move or change shape,
 * - **search** and the place panel, because the magnifier is in that bar everywhere and a result
 *   behaves the same wherever it was typed.
 *
 * The map surface is composed **only** on the destinations that are the map. This is not an
 * optimisation: MapLibre's `MapView` is a `SurfaceView`, which draws in its own window layer
 * above all Compose content regardless of z-order. Leaving it composed during the continent menu
 * painted the parchment straight over it.
 */
@Composable
fun TripailApp() {
    val languageViewModel: LanguageViewModel = hiltViewModel()
    val language by languageViewModel.language.collectAsStateWithLifecycle()

    // Outside everything, including the top bar and the nav graph: the language has to be in
    // place before the first string is resolved, or the first frame renders in the other one
    // and corrects itself visibly (V3.5.6).
    ProvideAppLanguage(language) {
        // Day or night for the whole app: the cards, the map's fog and the lanterns all follow
        // this one value (E10). "Automatic" is the phone's own dark mode.
        val settingsViewModel: AppSettingsViewModel = hiltViewModel()
        val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
        val night = when (settings.nightMode) {
            NightMode.AUTO -> isSystemInDarkTheme()
            NightMode.ON -> true
            NightMode.OFF -> false
        }
        SideEffect {
            DiscoverySound.enabled = settings.sound
            Haptics.enabled = settings.vibration
        }
        CompositionLocalProvider(
            LocalCartoonStyle provides if (night) CartoonStyle().night() else CartoonStyle(),
        ) {
            TripailContent(language = language, night = night)
        }
    }
}

/**
 * Everything below the language boundary.
 *
 * Split out only so [ProvideAppLanguage] can wrap it: the language is read from a view model,
 * and a composable cannot provide a local to itself.
 */
@Composable
private fun TripailContent(language: AppLanguage, night: Boolean) {
    val hostViewModel: MapHostViewModel = hiltViewModel()
    val searchViewModel: SearchViewModel = hiltViewModel()
    val mapHost = remember { MapHostState() }
    val chrome = remember { AppChromeState() }
    val navController = rememberNavController()
    val keyboard = LocalSoftwareKeyboardController.current

    val boundarySourceUri by hostViewModel.boundarySourceUri.collectAsStateWithLifecycle()
    val fogGeoJson by hostViewModel.fogGeoJson.collectAsStateWithLifecycle()
    val playerLocation by hostViewModel.playerLocation.collectAsStateWithLifecycle()
    val searchState by searchViewModel.state.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()

    LaunchedEffect(fogGeoJson) { mapHost.fog = fogGeoJson }

    val discoveredPlaces by hostViewModel.discoveredPlaces.collectAsStateWithLifecycle()
    LaunchedEffect(discoveredPlaces) { mapHost.discoveredPlaces = discoveredPlaces }
    val lanterns by hostViewModel.lanterns.collectAsStateWithLifecycle()
    LaunchedEffect(lanterns) { mapHost.lanterns = lanterns }
    val flights by hostViewModel.flights.collectAsStateWithLifecycle()
    LaunchedEffect(flights) { mapHost.flights = flights }

    // The "Discover" button: just here, or the whole trip (E6).
    val travelViewModel: TravelViewModel = hiltViewModel()
    val travelState by travelViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(travelViewModel) {
        travelViewModel.effects.collect { effect ->
            when (effect) {
                is TravelViewModel.Effect.ShowPosition -> mapHost.flyTo(
                    GeoBounds(
                        north = effect.latitude + HERE_SPAN_DEG,
                        south = effect.latitude - HERE_SPAN_DEG,
                        east = effect.longitude + HERE_SPAN_DEG,
                        west = effect.longitude - HERE_SPAN_DEG,
                    ),
                    animate = true,
                )
            }
        }
    }

    // "My story": while it plays, the map draws its frames instead of the live fog (E10).
    val playbackViewModel: HistoryPlaybackViewModel = hiltViewModel()
    val playbackFrame by playbackViewModel.frame.collectAsStateWithLifecycle()
    LaunchedEffect(playbackFrame) { mapHost.fogOverride = playbackFrame?.fog }
    LaunchedEffect(playbackViewModel) {
        playbackViewModel.camera.collect { mapHost.flyTo(it, animate = true) }
    }

    // "Nearby / what to see" and the note on a town (E10).
    val nearbyViewModel: NearbyViewModel = hiltViewModel()
    val nearbyState by nearbyViewModel.state.collectAsStateWithLifecycle()
    var nearbyRequest by remember { mutableStateOf<NearbyRequest?>(null) }
    val noteViewModel: PlaceNoteViewModel = hiltViewModel()
    val note by noteViewModel.text.collectAsStateWithLifecycle()

    // Discoveries while the app is on screen: the map's cover starts at once, the name and the
    // burst wait their turn. In the background nobody collects, so nothing piles up (E5).
    val celebrations = remember { CelebrationQueue() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(hostViewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            hostViewModel.discoveries.collect { event ->
                if (event is DiscoveryEvent.CityDiscovered) {
                    mapHost.coverReveal(event.lat, event.lng, event.radiusMeters)
                }
                celebrations.offer(event)
            }
        }
    }

    // The floor's title, unless a search took the camera into another country (P8). Cleared as
    // soon as the floor changes.
    var titleOverride by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(backStackEntry?.id) { titleOverride = null }

    LaunchedEffect(searchViewModel) {
        searchViewModel.effects.collectLatest { effect ->
            when (effect) {
                is SearchContract.Effect.OpenCountry -> {
                    chrome.closeSearch()
                    navController.navigate(
                        countryRoute(effect.iso2, effect.bounds, effect.continentId),
                    )
                }

                is SearchContract.Effect.FocusCamera -> {
                    chrome.closeSearch()
                    keyboard?.hide()
                    val floorCountry = backStackEntry?.floorCountryIso2()
                    titleOverride = effect.countryIso2
                        ?.takeIf { floorCountry != null && !it.equals(floorCountry, ignoreCase = true) }
                        ?.let { AreaLabels.country(it) }
                    mapHost.flyTo(effect.bounds, animate = true)
                }
            }
        }
    }

    val showsMap = backStackEntry?.destination?.isMapDestination() == true

    // No internet: one calm line at the top, which goes away by itself (E12). It comes back only
    // when the situation changes again, never as a nag.
    val online by rememberIsOnline()
    val offlineNow = showsMap && (!online || mapHost.loadFailed)
    var offlineBanner by remember { mutableStateOf(false) }
    LaunchedEffect(offlineNow) {
        offlineBanner = offlineNow
        if (offlineNow) {
            delay(OFFLINE_BANNER_MS)
            offlineBanner = false
        }
    }

    // Leaving search, by any route, starts the next search from an empty field.
    LaunchedEffect(chrome.isSearchOpen) {
        if (!chrome.isSearchOpen) searchViewModel.onIntent(SearchContract.Intent.Reset)
    }

    // Leaving the map drops the camera fence with it. A limit that outlives the continent that
    // set it would leave the next screen's camera stuck in a box nothing can unlock (V3.3.7).
    LaunchedEffect(showsMap) { if (!showsMap) mapHost.limitTo(null) }

    /**
     * The single back implementation (V3.2.3).
     *
     * The system gesture and the arrow in the bar call the same function with the same context,
     * so they cannot disagree — which is the bug this replaces.
     */
    val onBack: () -> Unit = {
        chrome.onBack(
            panelOpen = searchState.selection != null,
            onClosePanel = { searchViewModel.onIntent(SearchContract.Intent.DismissPanel) },
        )
    }
    /**
     * The map is created the first time a map level opens and then **kept**. It used to be
     * removed with `if (showsMap)`, which destroyed the MapLibre instance on every trip back to
     * the continent menu and built a new one — style, sources and GL context — on the way in.
     * Now it only fades out and hides.
     */
    var mapCreated by remember { mutableStateOf(false) }
    LaunchedEffect(showsMap) { if (showsMap) mapCreated = true }
    // Faded in only once styled and placed: fading in a blank or misplaced surface is what made
    // the transition look like a cut.
    val mapAlpha by animateFloatAsState(
        targetValue = if (showsMap && mapHost.isReady) 1f else 0f,
        animationSpec = tween(MAP_FADE_MILLIS),
        label = "map-fade",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // The same ocean the continent menu is drawn on, so the moment before the map is ready
        // reads as the menu's sea rather than as an empty screen.
        if (showsMap) {
            Box(modifier = Modifier.fillMaxSize().background(LocalCartoonStyle.current.oceanBlue))
        }
        if (mapCreated) {
            TripailMapSurface(
                host = mapHost,
                styleUri = hostViewModel.styleUri,
                boundarySourceUri = boundarySourceUri,
                // Selections replace each other: a region or country picked on the map takes over
                // from a city picked a moment ago, instead of leaving the city's panel behind.
                onFeatureTap = { tap ->
                    searchViewModel.onIntent(SearchContract.Intent.DismissPanel)
                    mapHost.onTap?.invoke(tap)
                },
                onPlaceTap = { place ->
                    // A city tapped on the map opens the very same panel a search result does.
                    searchViewModel.onIntent(SearchContract.Intent.PlacePicked(place.toPlace()))
                },
                language = language,
                night = night,
                visible = showsMap || mapAlpha > 0f,
                playerLocation = playerLocation,
                online = online,
                // Pinching out on a floor is the same as Back: one floor up (E7).
                onFloorUp = onBack,
                // The map stops above the footer: under Samsung's buttons nothing on it could be
                // read or tapped, and the attribution gets a line of its own instead of a pill
                // floating over the map.
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(bottom = MapAttributionHeight)
                    .graphicsLayer { alpha = mapAlpha },
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = mapAlpha }
                    // By night the footer is the night card colour, not a white strip (P8).
                    .background(if (night) LocalCartoonStyle.current.paperBg else ContinentPalette.menuSurface),
            ) {
                if (showsMap) MapAttribution()
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
        TripailNavHost(
            navController = navController,
            mapHost = mapHost,
            chrome = chrome,
            onPlayHistory = playbackViewModel::play,
        )

        // Registered after the NavHost on purpose: the most recently added callback wins, and
        // with it first the NavHost's own back handling took the gesture — so the system gesture
        // popped the stack by itself while the arrow went through [onBack] (V3.2.3).
        BackHandler(enabled = chrome.isVisible, onBack = onBack)

        AnimatedVisibility(
            visible = chrome.isVisible && playbackFrame == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                TripailTopBar(
                    title = titleOverride ?: chrome.title,
                    isSearchOpen = chrome.isSearchOpen,
                    query = searchViewModel.fieldText,
                    isSearching = searchState.isSearching,
                    onBack = onBack,
                    onOpenSearch = { chrome.openSearch() },
                    onQueryChange = {
                        searchViewModel.onIntent(SearchContract.Intent.QueryChanged(it))
                    },
                    onSubmit = {
                        keyboard?.hide()
                        searchViewModel.onIntent(SearchContract.Intent.Submit)
                    },
                )

                AnimatedVisibility(
                    visible = offlineBanner && !chrome.isSearchOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    OfflineBanner(modifier = Modifier.padding(top = 8.dp))
                }

                // Not on full-screen pages of their own (passport, import, settings): the buttons
                // would sit on top of their content. Back is still in the bar.
                val onOwnPage = backStackEntry?.destination?.let {
                    it.hasRoute<Passport>() || it.hasRoute<Import>() || it.hasRoute<Settings>()
                } == true
                if (!chrome.isSearchOpen && !onOwnPage) {
                    TripailSideActions(
                        // A toggle: pressed on the settings screen it closes it, instead of
                        // stacking another copy that needs its own Back.
                        onSettingsClick = {
                            if (backStackEntry?.destination?.hasRoute<Settings>() == true) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(Settings) { launchSingleTop = true }
                            }
                        },
                        // Same toggle as the cog: pressed on the passport it closes it.
                        onPassportClick = {
                            if (backStackEntry?.destination?.hasRoute<Passport>() == true) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(Passport) { launchSingleTop = true }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 12.dp),
                    )
                }

                if (chrome.isSearchOpen) {
                    SearchSuggestions(
                        suggestions = searchState.suggestions,
                        notFound = searchState.notFound,
                        failed = searchState.failed,
                        recent = if (searchViewModel.fieldText.isEmpty()) searchState.recent else emptyList(),
                        onPick = { place ->
                            keyboard?.hide()
                            searchViewModel.onIntent(SearchContract.Intent.SuggestionPicked(place))
                        },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        // Exactly one card at the bottom: the place sheet when a place is picked, otherwise the
        // current level's card — only once the map is ready, so "tap a country" does not arrive
        // before there is a country to tap. Every change is the old card down, the new one up.
        val selection = searchState.selection
        // A picked city brings its country's regions onto the map, instead of the region picked
        // before it staying lit behind the city's sheet.
        val placeCountry = selection?.takeIf { it.target is RevealTarget.Circle }?.countryIso2
        LaunchedEffect(placeCountry) { mapHost.focusPlaceCountry(placeCountry) }
        LaunchedEffect(selection?.target) {
            (selection?.target as? RevealTarget.Circle)?.let { noteViewModel.open(it.place) }
        }
        val bottomPanel: BottomPanel? = when {
            // Only on the map: the place sheet used to stay on top of the settings and the passport.
            playbackFrame != null -> null
            selection != null && showsMap -> BottomPanel(key = Triple(selection.label, selection.latitude, selection.longitude)) {
                PlaceDetailSheet(
                    selection = selection,
                    isApplying = searchState.isApplying,
                    onReveal = { searchViewModel.onIntent(SearchContract.Intent.Reveal) },
                    onCover = { searchViewModel.onIntent(SearchContract.Intent.Cover) },
                    onUndoMistake = { searchViewModel.onIntent(SearchContract.Intent.UndoMistake) },
                    onSights = {
                        val request = NearbyRequest.Town(selection.label, selection.latitude, selection.longitude)
                        nearbyRequest = request
                        nearbyViewModel.load(request)
                    },
                    note = note,
                    onNoteChange = noteViewModel::edit,
                    onNoteSaved = noteViewModel::save,
                )
            }
            // While a search has the camera in another country, the floor's own card (that
            // country's stats) would contradict the title, so there is none until the floor
            // changes (P8).
            showsMap && mapHost.isReady && titleOverride == null -> mapHost.levelPanel
            else -> null
        }
        // Once per arrival on the map, and only when location is already allowed: never a
        // permission prompt on its own.
        val mapUp = showsMap && mapHost.isReady
        val context = LocalContext.current
        LaunchedEffect(mapUp) {
            val allowed = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            if (mapUp && allowed) travelViewModel.checkTripHint()
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // On the map every card stands on the attribution footer.
                .then(
                    if (showsMap) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                            .padding(bottom = MapAttributionHeight)
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Once per install, and never together with the trip hint: one question at a time.
            val importHint: ImportHintViewModel = hiltViewModel()
            val importHintVisible by importHint.visible.collectAsStateWithLifecycle()
            // Not on short screens with large text: there the card reached the side buttons and
            // covered the passport (E12 review). The same import is in the settings.
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val roomForHint = configuration.screenHeightDp / configuration.fontScale >= MIN_HEIGHT_FOR_HINT_DP
            AnimatedVisibility(
                visible = importHintVisible && roomForHint && mapUp && !chrome.isSearchOpen &&
                    !travelState.showTripHint && backStackEntry?.destination?.hasRoute<World>() != true,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ImportHintCard(
                    onAccept = {
                        importHint.answered()
                        navController.navigate(Import) { launchSingleTop = true }
                    },
                    onDismiss = importHint::answered,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            // Rides on top of the bottom card, so it moves with it.
            TravelControls(
                state = travelState,
                // Not over a town's card either: "Explore" above "Reveal" were two teal buttons
                // with nearly the same word (E12 review). One action at a time.
                showButton = mapUp && !chrome.isSearchOpen && playbackFrame == null &&
                    searchState.selection == null &&
                    backStackEntry?.destination?.hasRoute<World>() != true,
                onJustHere = travelViewModel::discoverHere,
                onStartTravel = travelViewModel::startTravel,
                onStopTravel = travelViewModel::stopTravel,
                onDismissHint = travelViewModel::dismissTripHint,
                onMessageShown = travelViewModel::clearMessage,
                onOpenNearby = {
                    nearbyRequest = NearbyRequest.Player
                    nearbyViewModel.load(NearbyRequest.Player)
                },
            )
            AnimatedContent(
                targetState = bottomPanel,
                contentKey = { it?.key },
                transitionSpec = PanelMotion.swap(),
                contentAlignment = Alignment.BottomCenter,
                label = "bottom-panel",
                modifier = Modifier.fillMaxWidth(),
            ) { panel -> panel?.content?.invoke() }
        }

        // The story: the month written large, and a touch anywhere ends it.
        playbackFrame?.let { frame ->
            HistoryOverlay(label = frame.label, onStop = playbackViewModel::stop)
        }

        nearbyRequest?.let { request ->
            NearbySheet(
                title = when (request) {
                    NearbyRequest.Player -> stringResource(R.string.nearby_title)
                    is NearbyRequest.Town -> request.name
                },
                state = nearbyState,
                onPick = { item ->
                    nearbyRequest = null
                    // The player chose where to look, so the camera may fly there.
                    mapHost.flyTo(
                        GeoBounds(
                            north = item.place.latitude + NEARBY_SPAN_DEG,
                            south = item.place.latitude - NEARBY_SPAN_DEG,
                            east = item.place.longitude + NEARBY_SPAN_DEG,
                            west = item.place.longitude - NEARBY_SPAN_DEG,
                        ),
                        animate = true,
                    )
                },
                onDismiss = { nearbyRequest = null },
            )
        }

        // Above the cards, below the dialogs; takes no touches.
        val celebration = celebrations.current
        if (celebration != null) {
            if (showsMap) {
                DiscoveryCelebration(
                    event = celebration,
                    night = night,
                    project = mapHost::project,
                    onFinished = { celebrations.done() },
                )
            } else {
                // Off the map there is nothing to celebrate on; let the queue move on.
                LaunchedEffect(celebration) { celebrations.done() }
            }
        }

    }
}

private const val MAP_FADE_MILLIS = 320

/** Screen height (in text-scaled dp) below which the one-off import card is not shown. */
private const val MIN_HEIGHT_FOR_HINT_DP = 560f

/** How long the "no internet" line stays before it goes by itself. */
private const val OFFLINE_BANNER_MS = 6_000L

/** A narrow, quiet strip in the bar's own colours — not an error, just information. */
@Composable
private fun OfflineBanner(modifier: Modifier = Modifier) {
    val cartoon = LocalCartoonStyle.current
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = cartoon.paperBg,
        shadowElevation = 4.dp,
    ) {
        androidx.compose.material3.Text(
            text = stringResource(R.string.map_offline),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = cartoon.inkPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

/** A picked sight is framed a few streets across. */
private const val NEARBY_SPAN_DEG = 0.02

/** "Just here" frames a few streets around the player. */
private const val HERE_SPAN_DEG = 0.03

/** The country the current floor is about, or `null` above the country floor. */
private fun androidx.navigation.NavBackStackEntry.floorCountryIso2(): String? = when {
    destination.hasRoute<Country>() -> toRoute<Country>().iso2
    destination.hasRoute<Region>() -> toRoute<Region>().countryIso2
    else -> null
}

/** The levels that *are* the map — since E7 the world too. The splash and settings are not. */
private fun NavDestination.isMapDestination(): Boolean =
    hasRoute<World>() || hasRoute<Continent>() || hasRoute<Country>() || hasRoute<Region>() ||
        hasRoute<MapView>()
