package com.pracely.android.feature.home

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pracely.android.feature.packages.PackageListOverlays
import com.pracely.android.feature.packages.rememberPackageListState
import com.pracely.android.feature.review.launchInAppReview
import com.pracely.android.ui.brand.PracelyLogo
import com.pracely.android.ui.clipboard.copiedItem
import com.pracely.android.ui.notification.needsNotificationPermission
import com.pracely.core.ui.component.SlowLoading
import kotlinx.coroutines.delay

/** Lets Home settle before Play's rating card can cover it. */
private const val REVIEW_PROMPT_DELAY_MS = 1_000L
private const val MINUTE_MS = 60_000L

/** A phone on its side. The dock would cover the package on the board, so its button moves up. */
private val SHORT_WINDOW = 480.dp

@Composable
private fun isShortWindow(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { height.toDp() } < SHORT_WINDOW
}

/** What Home can lead to. */
data class HomeNavigation(
    val onAdd: () -> Unit,
    val onAddText: (String) -> Unit,
    val onPackage: (String) -> Unit,
    val onSearch: () -> Unit,
    val onAllPackages: () -> Unit,
    val onDeliveryTimes: () -> Unit,
    val onSettings: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeRoute(
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
    /** The package open beside the board, on a wide screen. */
    selectedPackageId: String? = null,
    listState: LazyListState = rememberLazyListState(),
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val board by viewModel.board.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val lastRefreshedAt by viewModel.lastRefreshedAt.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val packages = rememberPackageListState(viewModel::courierName, viewModel::isWebsiteOnly, viewModel::perform)

    val isShort = isShortWindow()

    HomeEffects(viewModel, navigation, snackbar)
    PackageListOverlays(packages, viewModel.undoOffers, snackbar)

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    // The bar insets its title 16 dp, and the list below 20.
                    PracelyLogo(height = 26.dp, contentDescription = "Pracely", Modifier.padding(start = 4.dp))
                },
                actions = {
                    if (isShort) {
                        FilledIconButton(onClick = navigation.onAdd, Modifier.testTag("fab_track")) {
                            Icon(Icons.Outlined.Add, contentDescription = "Track package")
                        }
                    }
                    IconButton(onClick = navigation.onSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search packages")
                    }
                    IconButton(onClick = navigation.onSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = { HomeDock(viewModel, navigation, offersOnly = isShort) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refreshAll,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            // A thin line instead of the floating spinner, which covers the board.
            indicator = {
                if (isRefreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .semantics { contentDescription = "Refreshing packages" },
                    )
                }
            },
        ) {
            when (val current = board) {
                null -> SlowLoading()
                else -> HomeBoardList(
                    board = current,
                    packages = packages,
                    listState = listState,
                    freshness = Freshness(lastRefreshedAt, isRefreshing, viewModel::refreshAll),
                    navigation = navigation,
                    selectedPackageId = selectedPackageId,
                )
            }
        }
    }
}

@Composable
private fun HomeDock(viewModel: HomeViewModel, navigation: HomeNavigation, offersOnly: Boolean) {
    val context = LocalContext.current
    val offer by viewModel.clipboardOffer.collectAsStateWithLifecycle()
    val isTracking by viewModel.isTrackingCopied.collectAsStateWithLifecycle()
    // Tracked whatever the answer is: notifications are a help, not a condition.
    val askThenTrack = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.trackCopied()
    }
    if (offersOnly && offer == null) return
    TrackDock(
        offer = offer,
        isTracking = isTracking,
        onTrackOffer = {
            // Add asks for itself when the copied text still needs a courier.
            if (offer?.courierId != null && needsNotificationPermission(context)) {
                askThenTrack.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.trackCopied()
            }
        },
        onDismissOffer = viewModel::dismissClipboardOffer,
        onAdd = navigation.onAdd,
    )
}

@Composable
private fun HomeEffects(viewModel: HomeViewModel, navigation: HomeNavigation, snackbar: SnackbarHostState) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenPackage -> navigation.onPackage(effect.shipmentId)
                is HomeEffect.OpenAdd -> navigation.onAddText(effect.text)
                is HomeEffect.Message -> snackbar.showSnackbar(effect.text, duration = SnackbarDuration.Short)
                HomeEffect.Refreshed -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Only while Home is visible: the day can change under an open app.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.onTimePassed()
                delay(MINUTE_MS)
            }
        }
    }

    // Runs each time Home returns to the screen; leaving cancels it.
    val activity = LocalActivity.current
    LaunchedEffect(activity) {
        if (activity == null) return@LaunchedEffect
        delay(REVIEW_PROMPT_DELAY_MS)
        if (viewModel.consumeDueReviewPrompt() && launchInAppReview(activity)) {
            viewModel.onReviewPromptLaunched()
        }
    }

    // Android only lets the app in front see the clipboard, so look again each time it is.
    val context = LocalContext.current
    val isInFront = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(viewModel, isInFront) {
        if (isInFront) viewModel.checkClipboard(context.copiedItem())
    }
}
