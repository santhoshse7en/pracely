// Naming: this file hosts the nav graph plus its route table.
@file:Suppress("MatchingDeclarationName")

package com.pracely.android.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.util.Consumer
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
import com.pracely.android.feature.home.HomeRoute
import com.pracely.android.feature.insights.InsightsRoute
import com.pracely.android.feature.settings.SettingsRoute
import com.pracely.android.feature.shipmentdetail.ShipmentDetailRoute
import com.pracely.android.tile.TrackPackageTileService

object PracelyRoutes {
    const val HOME = "home"
    const val ADD = "add?sharedText={sharedText}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val INSIGHTS = "insights"
    const val DETAIL = "shipment/{shipmentId}"

    /** Internal-only deep link used by notification PendingIntents; not exported in the manifest. */
    const val DETAIL_DEEP_LINK = "pracely://shipment/{shipmentId}"

    fun detail(shipmentId: String) = "shipment/$shipmentId"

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

    // Every callback goes through ifCurrent: a leaving screen still takes taps while it
    // animates out, and a second Back would pop Home too, leaving a blank screen.
    NavHost(
        navController = navController,
        startDestination = PracelyRoutes.HOME,
        enterTransition = { slideFadeIn(SlideDirection.Start) },
        exitTransition = { slideFadeOut(SlideDirection.Start) },
        popEnterTransition = { slideFadeIn(SlideDirection.End) },
        popExitTransition = { slideFadeOut(SlideDirection.End) },
    ) {
        composable(route = PracelyRoutes.HOME) { entry ->
            HomeRoute(
                onAddClick = { navController.ifCurrent(entry) { navigate(PracelyRoutes.add()) } },
                onSettingsClick = { navController.ifCurrent(entry) { navigate(PracelyRoutes.SETTINGS) } },
                onInsightsClick = { navController.ifCurrent(entry) { navigate(PracelyRoutes.INSIGHTS) } },
                onShipmentClick = { id -> navController.ifCurrent(entry) { navigate(PracelyRoutes.detail(id)) } },
                onTrackCopied = { text -> navController.ifCurrent(entry) { navigate(PracelyRoutes.add(text)) } },
                onBrandClick = { navController.navigateToHome() },
            )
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
            ShipmentDetailRoute(
                onBack = { navController.ifCurrent(entry) { popBackStack() } },
            )
        }
    }
}

/** Runs [action] only while [entry] is the current screen, so repeated taps can't navigate twice. */
private inline fun NavController.ifCurrent(entry: NavBackStackEntry, action: NavController.() -> Unit) {
    if (currentBackStackEntry?.id == entry.id) action()
}

/** Single Home on the back stack — never push a second blank Home entry. */
private fun NavController.navigateToHome() {
    if (currentDestination?.route == PracelyRoutes.HOME) return
    val landed = popBackStack(PracelyRoutes.HOME, inclusive = false)
    if (!landed) {
        navigate(PracelyRoutes.HOME) {
            launchSingleTop = true
        }
    }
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
