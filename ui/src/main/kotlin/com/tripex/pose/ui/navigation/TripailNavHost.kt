package com.tripex.pose.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.ui.platform.LocalContext
import com.tripex.pose.domain.usecase.StartLevel
import com.tripex.pose.ui.world.WorldRoute
import com.tripex.pose.ui.explore.ContinentRoute
import com.tripex.pose.ui.explore.CountryRoute
import com.tripex.pose.ui.explore.RegionRoute
import com.tripex.pose.ui.loading.TripLoadingScreen
import com.tripex.pose.ui.loading.WelcomeScreen
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tripex.pose.ui.map.MapRoute
import com.tripex.pose.ui.map.host.MapHostState
import com.tripex.pose.ui.importer.ImportRoute
import com.tripex.pose.ui.passport.PassportRoute
import com.tripex.pose.ui.settings.LanguageRoute
import com.tripex.pose.ui.settings.SettingsRoute
import com.tripex.pose.ui.shell.AppShellContract
import com.tripex.pose.ui.shell.AppShellViewModel
import com.tripex.pose.ui.shell.chrome.AppChromeState

private const val ENTER_MILLIS = 320
private const val EXIT_MILLIS = 240

/**
 * Initial scale of an entering screen (V3.6.1).
 *
 * Barely perceptible on purpose: the continent menu and the map are the same world at two
 * distances, so the transition should read as settling into place rather than as a slide
 * between two unrelated pages.
 */
private const val ENTER_SCALE = 1.03f

/**
 * Navigation graph: Loading → World → Continent → Country → Region → MapView.
 *
 * Back steps exactly one level at every stop, and it does so through the shared chrome rather
 * than through per-screen handlers (V3.2.3). `MapView` is reachable from the country and region
 * levels, which is why it is a leaf rather than part of the chain.
 *
 * Transitions are asymmetric on purpose: the incoming screen fades and settles in **over** the
 * outgoing one, which stays put. A symmetric crossfade left a window where neither screen was
 * opaque and the window background flashed through.
 */
@Composable
fun TripailNavHost(
    navController: NavHostController,
    mapHost: MapHostState,
    chrome: AppChromeState,
    modifier: Modifier = Modifier,
    onPlayHistory: () -> Unit = {},
    shellViewModel: AppShellViewModel = hiltViewModel(),
) {
    val shellState by shellViewModel.state.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Loading,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(ENTER_MILLIS)) + scaleIn(tween(ENTER_MILLIS), initialScale = ENTER_SCALE)
        },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { fadeOut(tween(EXIT_MILLIS)) },
    ) {
        composable<Loading> {
            // The splash has no chrome. Hidden in an effect rather than inline: composition can
            // run many times and must stay free of side effects, or the bar would be torn down
            // on every recomposition of the screen underneath it.
            LaunchedEffect(Unit) { chrome.hide() }
            var left by rememberSaveable { mutableStateOf(false) }
            TripLoadingScreen(
                state = shellState,
                // Leaves by itself once ready (E12) — once. First launch picks a language and
                // reads one welcome before the world appears (V3.5.2); afterwards this is a
                // straight line from the splash into the map. The splash never stays on the
                // stack, so Back never lands on it again.
                onReady = {
                    if (!left) {
                        left = true
                        if (shellState.needsLanguage) {
                            navController.navigate(Language) { popUpTo<Loading> { inclusive = true } }
                        } else {
                            enterMap(navController, mapHost, shellState.start)
                        }
                    }
                },
                onRetry = { shellViewModel.onIntent(AppShellContract.Intent.Retry) },
            )
        }

        // The top floor is the map itself now (E7); the continent flies itself into view.
        composable<World> { entry ->
            val activity = LocalContext.current.findActivity()
            WorldRoute(
                host = mapHost,
                chrome = chrome,
                onOpenContinent = { continentId ->
                    if (entry.isResumed()) navController.navigate(Continent(continentId = continentId.name))
                },
                // Nothing above the world: back leaves the app.
                onExit = { activity?.finish() },
            )
        }

        composable<Continent> { entry ->
            val continentId = entry.toRoute<Continent>().continentId
            ContinentRoute(
                host = mapHost,
                chrome = chrome,
                onOpenCountry = { iso2, bounds ->
                    if (entry.isResumed()) navController.navigate(countryRoute(iso2, bounds, continentId))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<Country> { entry ->
            val continentId = entry.toRoute<Country>().continentId
            CountryRoute(
                host = mapHost,
                chrome = chrome,
                onOpenMap = { area, bounds, label ->
                    if (entry.isResumed()) navController.navigate(mapViewRoute(area, bounds, label))
                },
                onOpenRegion = { regionId, countryIso2, bounds ->
                    if (entry.isResumed()) {
                        navController.navigate(regionRoute(regionId, countryIso2, bounds, continentId))
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<Region> { entry ->
            val continentId = entry.toRoute<Region>().continentId
            RegionRoute(
                host = mapHost,
                chrome = chrome,
                onOpenMap = { area, bounds, label ->
                    if (entry.isResumed()) navController.navigate(mapViewRoute(area, bounds, label))
                },
                // Replaces the country level rather than stacking on it, so back from the new
                // country goes to the continent — not into the old country's regions.
                onOpenCountry = { iso2, bounds ->
                    if (entry.isResumed()) {
                        navController.navigate(countryRoute(iso2, bounds, continentId)) {
                            popUpTo<Country> { inclusive = true }
                        }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<MapView> { entry ->
            MapRoute(
                host = mapHost,
                chrome = chrome,
                title = entry.toRoute<MapView>().label,
                onBack = { navController.popBackStack() },
            )
        }

        composable<Language> {
            // Nothing to navigate back to yet, and nothing to search — no bar here either.
            LaunchedEffect(Unit) { chrome.hide() }
            LanguageRoute(
                onPicked = { navController.navigate(Welcome) { popUpTo<Language> { inclusive = true } } },
            )
        }

        composable<Welcome> {
            LaunchedEffect(Unit) { chrome.hide() }
            WelcomeScreen(onStart = { enterMap(navController, mapHost, shellState.start) })
        }

        composable<Settings> {
            SettingsRoute(
                chrome = chrome,
                onBack = { navController.popBackStack() },
                onOpenImport = { navController.navigate(Import) { launchSingleTop = true } },
            )
        }

        composable<Import> {
            ImportRoute(
                chrome = chrome,
                onBack = { navController.popBackStack() },
                // Back to the map, whether this was opened from the settings or from the card.
                onShowMap = {
                    if (!navController.popBackStack<Settings>(inclusive = true)) navController.popBackStack()
                },
            )
        }

        composable<Passport> {
            PassportRoute(
                chrome = chrome,
                onBack = { navController.popBackStack() },
                // The story is told on the map, so the passport closes first.
                onPlayHistory = {
                    navController.popBackStack()
                    onPlayHistory()
                },
            )
        }
    }
}

/**
 * From the splash (or the language picker) onto the map (E7, change 1).
 *
 * Everything before the map (splash, language, welcome) is dropped from the stack, so Back on the
 * world leaves the app. When the player's
 * country is known, the stack World → Continent → Country is built at once and the app opens on
 * that country, with the camera already there.
 */
private fun enterMap(navController: NavHostController, mapHost: MapHostState, start: StartLevel) {
    navController.navigate(World) { popUpTo(navController.graph.id) { inclusive = true } }
    if (start is StartLevel.Country) {
        mapHost.flyTo(start.bounds, animate = false)
        navController.navigate(Continent(continentId = start.continentId))
        navController.navigate(countryRoute(start.iso2, start.bounds, start.continentId))
    }
}

private fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

/**
 * Whether [this] destination is the one fully on screen.
 *
 * A second tap on the same continent, country or region used to push a second copy of the next
 * level, because the first navigation was still mid-transition. A screen that is not resumed —
 * already leaving, or not yet arrived — no longer navigates at all, so a repeated tap is a no-op.
 */
private fun NavBackStackEntry.isResumed(): Boolean =
    lifecycle.currentState == Lifecycle.State.RESUMED

