// Naming: this file hosts the nav graph plus its route table.
@file:Suppress("MatchingDeclarationName")

package com.pracely.android.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.util.Consumer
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
            if (!navController.handleShareIntent(intent)) {
                navController.handleDeepLink(intent)
            }
        }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }

    // Cold start via the Share sheet: consume the launch intent exactly once.
    val handledLaunchShare = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!handledLaunchShare.value) {
            handledLaunchShare.value = true
            activity?.intent?.let { navController.handleShareIntent(it) }
        }
    }

    // No fade transitions: Home exit fadeOut + incomplete popEnter left the
    // Home destination stuck at alpha 0 (blank screen after Detail → Back).
    NavHost(
        navController = navController,
        startDestination = PracelyRoutes.HOME,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(route = PracelyRoutes.HOME) {
            HomeRoute(
                onAddClick = { navController.navigate(PracelyRoutes.add()) },
                onSettingsClick = { navController.navigate(PracelyRoutes.SETTINGS) },
                onInsightsClick = { navController.navigate(PracelyRoutes.INSIGHTS) },
                onShipmentClick = { id -> navController.navigate(PracelyRoutes.detail(id)) },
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
        ) {
            AddShipmentRoute(
                onBack = { navController.popBackStack() },
                onSaved = { id ->
                    navController.popBackStack()
                    navController.navigate(PracelyRoutes.detail(id))
                },
            )
        }
        composable(PracelyRoutes.SETTINGS) {
            SettingsRoute(
                onBack = { navController.popBackStack() },
                onAboutClick = { navController.navigate(PracelyRoutes.ABOUT) },
            )
        }
        composable(PracelyRoutes.ABOUT) {
            AboutRoute(onBack = { navController.popBackStack() })
        }
        composable(PracelyRoutes.INSIGHTS) {
            InsightsRoute(onBack = { navController.popBackStack() })
        }
        composable(
            route = PracelyRoutes.DETAIL,
            arguments = listOf(navArgument("shipmentId") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = PracelyRoutes.DETAIL_DEEP_LINK }),
        ) {
            ShipmentDetailRoute(
                onBack = { navController.popBackStack() },
            )
        }
    }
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
