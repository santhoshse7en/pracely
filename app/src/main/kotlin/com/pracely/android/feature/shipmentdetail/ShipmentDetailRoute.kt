package com.pracely.android.feature.shipmentdetail

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.ui.share.SUPPORT_EMAIL
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.ui.component.PracelyEmptyState
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.SlowLoading
import com.pracely.core.ui.theme.PracelySpacing
import kotlinx.coroutines.launch

/** One package: when it arrives, where it is, and what to do about it. */
@Composable
fun ShipmentDetailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** On a wide screen the package opens next to the board instead of over it. */
    besideHome: Boolean = false,
    windowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    viewModel: ShipmentDetailViewModel = hiltViewModel(),
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val isMissing by viewModel.isMissing.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isBoardGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    var dialog by rememberSaveable { mutableStateOf<PackageDialog?>(null) }
    val facts = remember(detail, uiState) {
        detail?.let {
            PackageFacts.of(
                detail = it,
                uiState = uiState,
                courierName = viewModel.courierDisplayName(),
                websiteUrl = viewModel.websiteUrl(),
                websiteOnly = viewModel.isWebsiteOnlyCourier(),
            )
        }
    }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.consumeMessage()
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSystemNotifications()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = windowInsets,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            PackageTopBar(
                facts = facts,
                actions = PackageMenuActions(
                    onBack = onBack,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onRename = { dialog = PackageDialog.RENAME },
                    onArchive = { viewModel.archiveShipment(onBack) },
                    onRestore = viewModel::unarchiveShipment,
                    onChangeCourier = { dialog = PackageDialog.COURIER },
                    onReport = { dialog = PackageDialog.REPORT },
                    onDelete = { dialog = PackageDialog.DELETE },
                ),
                showTitle = isBoardGone,
                besideHome = besideHome,
                windowInsets = windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
    ) { padding ->
        when {
            facts != null -> PackageContent(
                facts = facts,
                listState = listState,
                viewModel = viewModel,
                isRefreshing = uiState.isRefreshing,
                onDialog = { dialog = it },
                onCopied = {
                    // Newer Android shows its own message.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { snackbar.showSnackbar("Tracking number copied") }
                    }
                },
                contentPadding = padding,
            )
            isMissing -> PracelyEmptyState(
                title = "This package is no longer here",
                message = "It was deleted from this phone.",
                actionLabel = "Go back",
                onAction = onBack,
                modifier = Modifier.padding(padding),
            )
            else -> SlowLoading(Modifier.padding(padding))
        }
    }

    if (facts != null) {
        PackageDialogs(
            open = dialog,
            facts = facts,
            viewModel = viewModel,
            onDismiss = { dialog = null },
            onNoEmailApp = {
                scope.launch { snackbar.showSnackbar("No email app found. Write to $SUPPORT_EMAIL") }
            },
            onGone = onBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackageContent(
    facts: PackageFacts,
    listState: LazyListState,
    viewModel: ShipmentDetailViewModel,
    isRefreshing: Boolean,
    onDialog: (PackageDialog) -> Unit,
    onCopied: () -> Unit,
    contentPadding: PaddingValues,
) {
    val policy: RefreshPolicy by viewModel.refreshPolicy.collectAsStateWithLifecycle()
    val notificationBlock by viewModel.notificationBlock.collectAsStateWithLifecycle()
    val typicalHours by viewModel.typicalHours.collectAsStateWithLifecycle()
    var showAllScans by rememberSaveable { mutableStateOf(false) }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        indicator = {
            if (isRefreshing) {
                LinearProgressIndicator(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .semantics { contentDescription = "Refreshing this package" },
                )
            }
        },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = PracelySpacing.xs,
                bottom = PracelySpacing.xl + contentPadding.calculateBottomPadding(),
            ),
        ) {
            item(key = "board") {
                ReadableColumn {
                    PackageBoard(facts, typicalHours, Modifier.padding(horizontal = PracelySpacing.md))
                }
            }
            if (!facts.websiteOnly) {
                item(key = "freshness") {
                    ReadableColumn {
                        FreshnessRow(facts.shipment, policy, isRefreshing, onRefresh = { viewModel.refresh() })
                    }
                }
            }
            facts.notices().forEach { notice ->
                item(key = notice.name) {
                    ReadableColumn {
                        PackageNoticeCard(
                            notice = notice,
                            facts = facts,
                            onContinue = viewModel::continueTrackingSuccessor,
                            onReport = { onDialog(PackageDialog.REPORT) },
                            modifier = Modifier.padding(horizontal = PracelySpacing.md, vertical = PracelySpacing.xs),
                        )
                    }
                }
            }
            if (!facts.isSwitchingNumber) {
                packageJourney(
                    facts = facts,
                    showAll = showAllScans,
                    onShowAll = { showAllScans = true },
                    onOpenMap = { onDialog(PackageDialog.MAP) },
                )
                item(key = "rows") {
                    ReadableColumn {
                        PackageRows(
                            facts = facts,
                            notificationBlock = notificationBlock,
                            actions = PackageRowActions(
                                onMarkDelivered = viewModel::markDelivered,
                                onUnmarkDelivered = viewModel::unmarkDelivered,
                                onEditNote = { onDialog(PackageDialog.NOTE) },
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onCopied = onCopied,
                            ),
                        )
                    }
                }
            }
        }
    }
}
