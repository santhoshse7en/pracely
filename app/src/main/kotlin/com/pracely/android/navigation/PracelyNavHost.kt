// Naming: this file hosts the nav graph plus its route table.
@file:Suppress("MatchingDeclarationName")

package com.pracely.android.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.util.Consumer
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.pracely.android.feature.about.AboutRoute
import com.pracely.android.feature.addshipment.AddShipmentRoute
import com.pracely.android.feature.home.HomeNavigation
import com.pracely.android.feature.home.HomeRoute
import com.pracely.android.feature.insights.InsightsRoute
import com.pracely.android.feature.packages.PackagesRoute
import com.pracely.android.feature.settings.SettingsRoute
import com.pracely.android.feature.shipmentdetail.ShipmentDetailRoute
import com.pracely.android.tile.TrackPackageTileService

object PracelyRoutes {
    const val HOME = "home"
    const val ADD = "add?sharedText={sharedText}"
    const val PACKAGES = "packages?search={search}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val INSIGHTS = "insights"
    const val DETAIL = "shipment/{shipmentId}"

    /** Internal-only deep link used by notification PendingIntents; not exported in the manifest. */
    const val DETAIL_DEEP_LINK = "pracely://shipment/{shipmentId}"

    fun detail(shipmentId: String) = "shipment/$shipmentId"

    fun packages(search: Boolean = false) = "packages?search=$search"

    fun add(sharedText: String? = null): String =
        if (sharedText.isNullOrBlank()) "add" else "add?sharedText=${Uri.encode(sharedText)}"
}

@Composable
fun PracelyNavHost() {
    val navController = rememberNavController()

    // Cold-start deep links are handled by NavHost from the activity intent; this
    // covers notification taps and share-sheet sends arriving while alive.
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(navController, activity) {
        val listener = Consumer<Intent> { intent ->
            if (!navController.handleShareIntent(intent) && !navController.handleTileIntent(intent)) {
                navController.handleDeepLink(intent)
            }
        }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }

    // Cold start via the Share sheet or the tile: consume the launch intent exactly once.
    val handledLaunchIntent = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!handledLaunchIntent.value) {
            handledLaunchIntent.value = true
            activity?.intent?.let { navController.handleShareIntent(it) || navController.handleTileIntent(it) }
        }
    }

    val twoPanes = isWideEnoughForTwoPanes()
    // Shared, so the board stays where it was when a package opens beside it.
    val boardPosition = rememberLazyListState()

    // Every callback goes through ifCurrent: a leaving screen still takes taps while it
    // animates out, and a second Back would pop Home too, leaving a blank screen.
    NavHost(
        navController = navController,
        startDestination = PracelyRoutes.HOME,
        enterTransition = { if (keepsBoard(twoPanes)) EnterTransition.None else slideFadeIn(SlideDirection.Start) },
        exitTransition = { if (keepsBoard(twoPanes)) ExitTransition.None else slideFadeOut(SlideDirection.Start) },
        popEnterTransition = { if (keepsBoard(twoPanes)) EnterTransition.None else slideFadeIn(SlideDirection.End) },
        popExitTransition = { if (keepsBoard(twoPanes)) ExitTransition.None else slideFadeOut(SlideDirection.End) },
    ) {
        composable(route = PracelyRoutes.HOME) { entry ->
            val home = navController.homeNavigation(entry)
            if (twoPanes) {
                TwoPanes(
                    start = { HomeRoute(home, listState = boardPosition) },
                    end = { NoPackageOpen() },
                )
            } else {
                HomeRoute(home, listState = boardPosition)
            }
        }
        composable(
            route = PracelyRoutes.ADD,
            arguments = listOf(
                navArgument("sharedText") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            AddShipmentRoute(
                onBack = { navController.ifCurrent(entry) { popBackStack() } },
                onSaved = { id ->
                    navController.ifCurrent(entry) {
                        navigate(PracelyRoutes.detail(id)) {
                            popUpTo(PracelyRoutes.ADD) { inclusive = true }
                        }
                    }
                },
            )
        }
        composable(
            route = PracelyRoutes.PACKAGES,
            arguments = listOf(
                navArgument("search") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            PackagesRoute(
                onBack = { navController.ifCurrent(entry) { popBackStack() } },
                onPackage = { id -> navController.ifCurrent(entry) { navigate(PracelyRoutes.detail(id)) } },
                startTyping = entry.arguments?.getBoolean("search") == true,
            )
        }
        composable(PracelyRoutes.SETTINGS) { entry ->
            SettingsRoute(
                onBack = { navController.ifCurrent(entry) { popBackStack() } },
                onAboutClick = { navController.ifCurrent(entry) { navigate(PracelyRoutes.ABOUT) } },
            )
        }
        composable(PracelyRoutes.ABOUT) { entry ->
            AboutRoute(onBack = { navController.ifCurrent(entry) { popBackStack() } })
        }
        composable(PracelyRoutes.INSIGHTS) { entry ->
            InsightsRoute(onBack = { navController.ifCurrent(entry) { popBackStack() } })
        }
        composable(
            route = PracelyRoutes.DETAIL,
            arguments = listOf(navArgument("shipmentId") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = PracelyRoutes.DETAIL_DEEP_LINK }),
        ) { entry ->
            val back = { navController.ifCurrent(entry) { popBackStack() } }
            if (twoPanes) {
                val board = remember(entry) { navController.getBackStackEntry(PracelyRoutes.HOME) }
                TwoPanes(
                    start = {
                        HomeRoute(
                            navController.homeNavigation(entry),
                            selectedPackageId = entry.arguments?.getString("shipmentId"),
                            listState = boardPosition,
                            viewModel = hiltViewModel(board),
                        )
                    },
                    end = { ShipmentDetailRoute(onBack = back, besideHome = true) },
                )
            } else {
                ShipmentDetailRoute(onBack = back)
            }
        }
    }
}

/** Where Home leads. A package opened next to another one replaces it, so Back still closes it. */
private fun NavController.homeNavigation(entry: NavBackStackEntry) = HomeNavigation(
    onAdd = { ifCurrent(entry) { navigate(PracelyRoutes.add()) } },
    onAddText = { text -> ifCurrent(entry) { navigate(PracelyRoutes.add(text)) } },
    onPackage = { id ->
        ifCurrent(entry) {
            if (entry.arguments?.getString("shipmentId") != id) {
                navigate(PracelyRoutes.detail(id)) {
                    if (entry.destination.route == PracelyRoutes.DETAIL) {
                        popUpTo(PracelyRoutes.DETAIL) { inclusive = true }
                    }
                }
            }
        }
    },
    onSearch = { ifCurrent(entry) { navigate(PracelyRoutes.packages(search = true)) } },
    onAllPackages = { ifCurrent(entry) { navigate(PracelyRoutes.packages()) } },
    onDeliveryTimes = { ifCurrent(entry) { navigate(PracelyRoutes.INSIGHTS) } },
    onSettings = { ifCurrent(entry) { navigate(PracelyRoutes.SETTINGS) } },
)

/** With two panes the board stays put, so only the package next to it changes. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.keepsBoard(twoPanes: Boolean): Boolean {
    val withBoard = setOf(PracelyRoutes.HOME, PracelyRoutes.DETAIL)
    return twoPanes && initialState.destination.route in withBoard && targetState.destination.route in withBoard
}

/** Runs [action] only while [entry] is the current screen, so repeated taps can't navigate twice. */
private inline fun NavController.ifCurrent(entry: NavBackStackEntry, action: NavController.() -> Unit) {
    if (currentBackStackEntry?.id == entry.id) action()
}

/** Routes "Share to Pracely" text into the Add flow. Returns true when consumed. */
private fun NavController.handleShareIntent(intent: Intent): Boolean {
    if (intent.action != Intent.ACTION_SEND || intent.type != "text/plain") return false
    val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
    if (text.isBlank()) return false
    navigate(PracelyRoutes.add(text))
    return true
}

/** Opens Add for the Quick Settings tile. Returns true when consumed. */
private fun NavController.handleTileIntent(intent: Intent): Boolean {
    if (intent.action != TrackPackageTileService.ACTION_TRACK_PACKAGE) return false
    // Reopening from Recents replays the tile's intent; the user asked for the app, not for Add.
    val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    // Already adding: keep what they typed.
    if (!fromRecents && currentDestination?.route != PracelyRoutes.ADD) navigate(PracelyRoutes.add())
    return true
}
