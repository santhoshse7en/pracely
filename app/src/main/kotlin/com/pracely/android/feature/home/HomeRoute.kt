package com.pracely.android.feature.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.pracely.android.feature.review.launchInAppReview
import com.pracely.android.ui.brand.PracelyBrandMark
import com.pracely.android.ui.format.failedRefreshLine
import com.pracely.android.ui.format.formatRelativeAgo
import com.pracely.android.ui.format.formatShortRelativeAgo
import com.pracely.android.ui.format.highlightQueryMatch
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.IconText
import com.pracely.core.ui.component.PackageKindAvatar
import com.pracely.core.ui.component.PracelyCard
import com.pracely.core.ui.component.PracelyEmptyState
import com.pracely.core.ui.component.shipmentStatusColor
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.domain.copy.HomeCardCopy
import com.pracely.domain.copy.HomeWeatherCopy
import com.pracely.domain.copy.PrivacyCopy
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.merchant.displayLabel
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.displayLabel
import com.pracely.domain.model.packageKind
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentFilter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** Lets Home settle before Play's rating card can cover it. */
private const val REVIEW_PROMPT_DELAY_MS = 1_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeRoute(
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onInsightsClick: () -> Unit,
    onShipmentClick: (String) -> Unit,
    onBrandClick: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val lastRefreshedAt by viewModel.lastRefreshedAt.collectAsStateWithLifecycle()
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val pagingItems = viewModel.shipments.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    var showPrivacyInfo by remember { mutableStateOf(false) }
    var freshnessPulse by remember { mutableStateOf<HomeRefreshPulse?>(null) }
    val scope = rememberCoroutineScope()
    // Icon-only whenever the list is longer than the screen, so the label never covers a row.
    val fabExpanded by remember {
        derivedStateOf { !listState.canScrollForward && !listState.canScrollBackward }
    }

    fun resetToHomeSurface() {
        if (uiState.isSearchVisible) viewModel.closeSearch()
        scope.launch { listState.animateScrollToItem(0) }
        onBrandClick()
    }

    BackHandler(enabled = uiState.isSearchVisible) {
        viewModel.closeSearch()
    }

    // Success → footer pulse + light haptic. Failures only → short snackbar.
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(viewModel) {
        viewModel.refreshPulse.collectLatest { pulse ->
            freshnessPulse = pulse
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.refreshError.collectLatest { message ->
            snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.undoOffers.collectLatest { change ->
            val name = packageDisplayTitle(
                change.shipment,
                viewModel.courierDisplayName(change.shipment.courierId),
            )
            val done = when (change) {
                is HomeUndo.Deleted -> "deleted"
                is HomeUndo.MarkedDelivered -> "marked delivered"
                is HomeUndo.Archived -> "archived"
            }
            val result = snackbar.showSnackbar(
                message = "$name $done",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo(change)
        }
    }

    // Runs each time Home returns to the screen; leaving or searching cancels it.
    val activity = LocalActivity.current
    LaunchedEffect(activity, uiState.isSearchVisible) {
        if (activity == null || uiState.isSearchVisible) return@LaunchedEffect
        delay(REVIEW_PROMPT_DELAY_MS)
        if (viewModel.consumeDueReviewPrompt() && launchInAppReview(activity)) {
            viewModel.onReviewPromptLaunched()
        }
    }

    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.isSearchVisible) {
        if (uiState.isSearchVisible) searchFocusRequester.requestFocus()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (uiState.isSearchVisible) {
                HomeSearchTopBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    onCommitQuery = viewModel::rememberSearch,
                    onClose = viewModel::closeSearch,
                    focusRequester = searchFocusRequester,
                )
            } else {
                var overflowOpen by remember { mutableStateOf(false) }
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(
                                    onClick = { resetToHomeSurface() },
                                    onClickLabel = "Go to Home",
                                )
                                .padding(end = 8.dp)
                                .semantics { contentDescription = "Pracely Home" },
                        ) {
                            PracelyBrandMark(size = 28.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pracely",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        val actionTint = MaterialTheme.colorScheme.onSurface
                        IconButton(onClick = viewModel::openSearch) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search shipments",
                                tint = actionTint,
                            )
                        }
                        IconButton(onClick = onSettingsClick) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = actionTint,
                            )
                        }
                        Box {
                            IconButton(onClick = { overflowOpen = true }) {
                                Icon(
                                    Icons.Outlined.MoreVert,
                                    contentDescription = "More options",
                                    tint = actionTint,
                                )
                            }
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Insights") },
                                    onClick = {
                                        overflowOpen = false
                                        onInsightsClick()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Insights, contentDescription = null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Refresh") },
                                    onClick = {
                                        overflowOpen = false
                                        viewModel.refreshAll()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Privacy") },
                                    onClick = {
                                        overflowOpen = false
                                        showPrivacyInfo = true
                                    },
                                    leadingIcon = {
                                        Icon(PracelyIcons.Shield, contentDescription = null)
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (!uiState.isSearchVisible) {
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    expanded = fabExpanded,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 6.dp,
                    ),
                    icon = {
                        Icon(
                            Icons.Outlined.Add,
                            // The button hides its text from TalkBack, so the icon names it.
                            contentDescription = "Track package",
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    text = {
                        Text(
                            text = "Track package",
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    modifier = Modifier
                        .widthIn(max = 208.dp)
                        .testTag("fab_track"),
                )
            }
        },
    ) { padding ->
        if (showPrivacyInfo) {
            HomePrivacySheet(onDismiss = { showPrivacyInfo = false })
        }
        // A thin bar instead of the floating Material spinner, which was sticking over the
        // list (and search field) after a pull. Success feedback lives in the footer.
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing && !uiState.isSearchVisible,
            onRefresh = {
                viewModel.refreshAll()
                pagingItems.refresh()
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            indicator = {
                if (uiState.isRefreshing && !uiState.isSearchVisible) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .semantics { contentDescription = "Refreshing packages" },
                    )
                }
            },
        ) {
            if (uiState.isSearchVisible) {
                val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
                HomeSearchResults(
                    query = uiState.searchQuery,
                    items = pagingItems,
                    recentSearches = recentSearches,
                    courierSuggestions = remember { viewModel.searchCourierSuggestions() },
                    courierName = { viewModel.courierDisplayName(it) },
                    onSuggestionClick = { suggestion ->
                        viewModel.setSearchQuery(suggestion)
                        viewModel.rememberSearch(suggestion)
                    },
                    onShipmentClick = {
                        if (uiState.searchQuery.isNotBlank()) {
                            viewModel.rememberSearch(uiState.searchQuery)
                        }
                        viewModel.closeSearch()
                        onShipmentClick(it)
                    },
                )
            } else {
                HomeContent(
                    listState = listState,
                    counts = counts,
                    categoryCounts = categoryCounts,
                    uiState = uiState,
                    items = pagingItems,
                    onFilterSelect = viewModel::setFilter,
                    onCategorySelect = viewModel::setCategoryFilter,
                    onShipmentClick = onShipmentClick,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onMarkDelivered = viewModel::markDelivered,
                    onDelete = viewModel::deleteShipment,
                    onArchive = viewModel::archiveShipment,
                    onUnarchive = viewModel::unarchiveShipment,
                    onRename = viewModel::updateTitle,
                    onAddClick = onAddClick,
                    lastRefreshedAt = lastRefreshedAt,
                    freshnessPulse = freshnessPulse,
                    courierName = { viewModel.courierDisplayName(it) },
                )
            }
        }
    }
}

/** Context beats ritual: the headline tells the delivery story of the day. */
@Composable
private fun HomeWeatherHeader(
    counts: ShipmentCounts,
    lead: Shipment?,
    modifier: Modifier = Modifier,
) {
    val brief = remember(
        counts.active,
        counts.completed,
        counts.arrivingToday,
        counts.returning,
        lead?.id,
        lead?.status,
        lead?.lastKnownLocation,
        lead?.etaEpochMillis,
    ) {
        HomeWeatherCopy.brief(
            counts = counts,
            leadStatus = lead?.status,
            leadLocation = lead?.lastKnownLocation,
            leadEtaEpochMillis = lead?.etaEpochMillis,
        )
    }
    Column(modifier = modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = brief.greeting,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        if (brief.summary.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = brief.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        val travelFocus = brief.travelFocus
        if (travelFocus != null) {
            travelFocus.arrivalLine?.let { arrival ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = arrival,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(6.dp))
            TravelProgressBar(progress = travelFocus.progress)
        } else {
            val lastSeenLabel = brief.lastSeenLabel
            val lastSeenPlace = brief.lastSeenPlace
            if (lastSeenLabel != null && lastSeenPlace != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.semantics(mergeDescendants = true) { },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconText(
                        icon = Icons.Outlined.Place,
                        text = lastSeenLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lastSeenPlace,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Informative pulse — not tappable; makes a solo shipment feel alive. */
@Composable
private fun TravelProgressBar(
    progress: Float,
    segments: Int = 10,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(segments) { index ->
            val filled = (index + 1) / segments.toFloat() <= progress + 0.05f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (filled) 5.dp else 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (filled) accent else track),
            )
        }
    }
}

@Composable
private fun HomeContent(
    listState: LazyListState,
    counts: ShipmentCounts,
    categoryCounts: Map<ShoppingCategory, Int>,
    uiState: HomeUiState,
    items: LazyPagingItems<Shipment>,
    onFilterSelect: (ShipmentFilter) -> Unit,
    onCategorySelect: (ShoppingCategory?) -> Unit,
    onShipmentClick: (String) -> Unit,
    onToggleFavorite: (Shipment) -> Unit,
    onMarkDelivered: (Shipment) -> Unit,
    onDelete: (Shipment) -> Unit,
    onArchive: (Shipment) -> Unit,
    onUnarchive: (Shipment) -> Unit,
    onRename: (Shipment, String?) -> Unit,
    onAddClick: () -> Unit,
    lastRefreshedAt: Long?,
    freshnessPulse: HomeRefreshPulse?,
    courierName: (CourierId) -> String,
) {
    val context = LocalContext.current
    val isEmpty = items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0
    val isFiltering = uiState.searchQuery.isNotBlank() || uiState.categoryFilter != null
    // Only one swipe rail may be open at a time, matching iOS list behavior.
    var openRowKey by remember { mutableStateOf<String?>(null) }
    var actionsShipment by remember { mutableStateOf<Shipment?>(null) }
    var renameShipment by remember { mutableStateOf<Shipment?>(null) }
    val leadShipment = remember(items.itemCount, items.loadState.refresh, counts.active) {
        if (items.itemCount == 0) {
            null
        } else {
            (0 until minOf(items.itemCount, 8))
                .mapNotNull { items.peek(it) }
                .firstOrNull { !it.status.isTerminal }
                ?: items.peek(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        item(key = "greeting") {
            HomeWeatherHeader(
                counts = counts,
                lead = leadShipment,
            )
        }
        item(key = "filters") {
            FilterRow(
                selected = uiState.filter,
                counts = counts,
                onSelect = onFilterSelect,
                modifier = Modifier.padding(top = PracelySpacing.xs, bottom = PracelySpacing.xs),
            )
        }
        // The chip row appears only once deliveries span two or more categories;
        // a single-category list gains nothing from a filter.
        if (categoryCounts.size >= 2) {
            item(key = "categories") {
                CategoryRow(
                    counts = categoryCounts,
                    selected = uiState.categoryFilter,
                    onSelect = onCategorySelect,
                    modifier = Modifier.padding(bottom = PracelySpacing.xs),
                )
            }
        }
        if (isEmpty && isFiltering) {
            item(key = "no_matches") {
                NoMatchesState(query = uiState.searchQuery, category = uiState.categoryFilter)
            }
        } else if (isEmpty) {
            item(key = "empty") {
                HomeEmptyState(filter = uiState.filter, onAddClick = onAddClick)
            }
        } else if (items.loadState.refresh is LoadState.Loading && items.itemCount == 0) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(
                count = items.itemCount,
                key = items.itemKey { it.id.value },
            ) { index ->
                val shipment = items[index] ?: return@items
                val name = courierName(shipment.courierId)
                SwipeableShipmentCard(
                    shipment = shipment,
                    courierName = name,
                    isRefreshing = uiState.isRefreshing,
                    refreshStaggerIndex = index,
                    isAnotherRowOpen = openRowKey != null && openRowKey != shipment.id.value,
                    onOpened = { openRowKey = shipment.id.value },
                    onClick = { onShipmentClick(shipment.id.value) },
                    onLongClick = { actionsShipment = shipment },
                    onToggleFavorite = { onToggleFavorite(shipment) },
                    onMarkDelivered = { onMarkDelivered(shipment) },
                    onDelete = { onDelete(shipment) },
                    onArchiveToggle = {
                        if (shipment.archivedAtEpochMillis != null) {
                            onUnarchive(shipment)
                        } else {
                            onArchive(shipment)
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = PracelySpacing.xxs)
                        .animateItem(),
                )
            }
            if (!isFiltering && uiState.filter == ShipmentFilter.ACTIVE && items.itemCount >= 2) {
                item(key = "recent_activity") {
                    HomeRecentActivity(
                        shipments = remember(items.itemCount, items.loadState.refresh) {
                            (0 until minOf(items.itemCount, 8))
                                .mapNotNull { items.peek(it) }
                                .sortedByDescending {
                                    it.lastRefreshedAtEpochMillis ?: it.updatedAtEpochMillis
                                }
                                .take(4)
                        },
                        courierName = courierName,
                    )
                }
            }
            if (!isFiltering && uiState.filter == ShipmentFilter.ACTIVE) {
                item(key = "freshness_footer") {
                    HomeFreshnessFooter(
                        lastRefreshedAt = lastRefreshedAt,
                        pulse = freshnessPulse,
                    )
                }
            }
        }
    }

    actionsShipment?.let { shipment ->
        val name = courierName(shipment.courierId)
        PackageActionsSheet(
            shipment = shipment,
            courierName = name,
            onDismiss = { actionsShipment = null },
            onRename = {
                actionsShipment = null
                renameShipment = shipment
            },
            onFavorite = {
                onToggleFavorite(shipment)
                actionsShipment = null
            },
            onShare = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${packageDisplayTitle(shipment, name)} — ${shipment.status.displayLabel()} via $name",
                    )
                }
                context.startActivity(Intent.createChooser(send, "Share shipment"))
                actionsShipment = null
            },
            onArchive = {
                if (shipment.archivedAtEpochMillis != null) onUnarchive(shipment) else onArchive(shipment)
                actionsShipment = null
            },
            onDelete = {
                onDelete(shipment)
                actionsShipment = null
            },
        )
    }

    renameShipment?.let { shipment ->
        val name = courierName(shipment.courierId)
        HomeRenameDialog(
            currentTitle = packageDisplayTitle(shipment, name),
            onDismiss = { renameShipment = null },
            onConfirm = { title ->
                onRename(shipment, title)
                renameShipment = null
            },
        )
    }
}

/**
 * Progressive iOS Mail swipe: little → Archive, more → Delete,
 * full swipe → delete with Undo. Right swipe still reveals Delivered + Share + Favorite.
 */
@Composable
private fun SwipeableShipmentCard(
    shipment: Shipment,
    courierName: String,
    isRefreshing: Boolean,
    refreshStaggerIndex: Int = 0,
    isAnotherRowOpen: Boolean,
    onOpened: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkDelivered: () -> Unit,
    onDelete: () -> Unit,
    onArchiveToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val canMarkDelivered = !shipment.status.isTerminal && !shipment.manualDelivered &&
        shipment.archivedAtEpochMillis == null
    val archived = shipment.archivedAtEpochMillis != null

    val leadingActions = buildList {
        if (canMarkDelivered) {
            add(
                SwipeAction(
                    icon = Icons.Outlined.Check,
                    label = "Delivered",
                    containerColor = Color(0xFF2E7D32),
                    contentColor = Color.White,
                    onClick = onMarkDelivered,
                ),
            )
        }
        add(
            SwipeAction(
                icon = if (shipment.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                label = if (shipment.isFavorite) "Unstar" else "Favorite",
                containerColor = Color(0xFFF9A825),
                contentColor = Color(0xFF1A1A1A),
                onClick = onToggleFavorite,
            ),
        )
        add(
            SwipeAction(
                icon = Icons.Outlined.Share,
                label = "Share",
                containerColor = Color(0xFF1976D2),
                contentColor = Color.White,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "${packageDisplayTitle(
                                shipment,
                                courierName,
                            )} — ${shipment.status.displayLabel()} via $courierName",
                        )
                    }
                    context.startActivity(Intent.createChooser(send, "Share shipment"))
                },
            ),
        )
    }

    SwipeActionsRow(
        leadingActions = leadingActions,
        trailingPeek = SwipeAction(
            icon = if (archived) Icons.Outlined.Unarchive else Icons.Outlined.Inventory2,
            label = if (archived) "Restore" else "Archive",
            containerColor = Color(0xFF78909C),
            contentColor = Color.White,
            onClick = onArchiveToggle,
        ),
        trailingDestructive = SwipeAction(
            icon = Icons.Outlined.Delete,
            label = "Delete",
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            onClick = onDelete,
        ),
        closeSignal = isAnotherRowOpen,
        onOpened = onOpened,
        onTrailingFullSwipe = onDelete,
        modifier = modifier,
    ) { isOpen, requestClose ->
        ShipmentCard(
            shipment = shipment,
            courierName = courierName,
            isRefreshing = isRefreshing,
            refreshStaggerIndex = refreshStaggerIndex,
            onClick = { if (isOpen) requestClose() else onClick() },
            onLongClick = onLongClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = RoundedCornerShape(28.dp),
                placeholder = {
                    Text(
                        text = "Search deliveries",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) onQueryChange("") else onClose()
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = if (query.isNotEmpty()) {
                                "Clear search"
                            } else {
                                "Close search"
                            },
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { onCommitQuery(query) },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
private fun HomeSearchResults(
    query: String,
    items: LazyPagingItems<Shipment>,
    recentSearches: List<String>,
    courierSuggestions: List<String>,
    courierName: (CourierId) -> String,
    onSuggestionClick: (String) -> Unit,
    onShipmentClick: (String) -> Unit,
) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        SearchSuggestionsPanel(
            recentSearches = recentSearches,
            courierSuggestions = courierSuggestions,
            onSuggestionClick = onSuggestionClick,
        )
        return
    }

    val matchingRecent = remember(trimmed, recentSearches) {
        recentSearches.filter {
            it.contains(trimmed, ignoreCase = true) &&
                !it.equals(trimmed, ignoreCase = true)
        }
    }
    val isLoading = items.loadState.refresh is LoadState.Loading && items.itemCount == 0
    val isEmpty = items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0

    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        isEmpty && matchingRecent.isEmpty() -> {
            SearchEmptyState()
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (matchingRecent.isNotEmpty()) {
                    item(key = "recent-header") {
                        Text(
                            text = "Recent",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(
                        count = matchingRecent.size,
                        key = { "recent-${matchingRecent[it]}" },
                    ) { index ->
                        val label = matchingRecent[index]
                        RecentSearchRow(
                            label = label,
                            onClick = { onSuggestionClick(label) },
                        )
                    }
                    if (!isEmpty) {
                        item(key = "recent-divider") {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                if (isEmpty) {
                    item(key = "no-matches") {
                        SearchEmptyState()
                    }
                } else {
                    item(key = "result-count") {
                        Text(
                            text = if (items.itemCount == 1) {
                                "1 result"
                            } else {
                                "${items.itemCount} results"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                    items(
                        count = items.itemCount,
                        key = items.itemKey { it.id.value },
                    ) { index ->
                        val shipment = items[index] ?: return@items
                        ShipmentCard(
                            shipment = shipment,
                            courierName = courierName(shipment.courierId),
                            isRefreshing = false,
                            highlightQuery = trimmed,
                            onClick = { onShipmentClick(shipment.id.value) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSuggestionsPanel(
    recentSearches: List<String>,
    courierSuggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
    ) {
        IconText(
            icon = Icons.Outlined.Search,
            text = "Search deliveries",
            iconTint = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        SearchHintLine("Tracking number")
        SearchHintLine("Courier")
        SearchHintLine("Merchant")
        SearchHintLine("Package title")

        if (recentSearches.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Recent",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            recentSearches.forEach { label ->
                RecentSearchRow(
                    label = label,
                    onClick = { onSuggestionClick(label) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Popular couriers",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        FlowSuggestionChips(
            labels = courierSuggestions,
            onClick = onSuggestionClick,
        )
    }
}

@Composable
private fun SearchHintLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecentSearchRow(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FlowSuggestionChips(
    labels: List<String>,
    onClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEach { label ->
            AssistChip(
                onClick = { onClick(label) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun SearchEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "No deliveries found",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Try a tracking number,\ncourier name or package title.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun refreshBreath(): Float {
    val breath by rememberInfiniteTransition(label = "packageBreath").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    return breath
}

@Composable
private fun HomeFreshnessFooter(
    lastRefreshedAt: Long?,
    pulse: HomeRefreshPulse?,
) {
    val relative = formatShortRelativeAgo(lastRefreshedAt) ?: formatRelativeAgo(lastRefreshedAt)
    var showJustNow by remember { mutableStateOf(false) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(pulse?.atEpochMillis) {
        val current = pulse ?: return@LaunchedEffect
        showJustNow = true
        fade.snapTo(0.35f)
        fade.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        )
        kotlinx.coroutines.delay(8_000)
        if (pulse.atEpochMillis == current.atEpochMillis) {
            showJustNow = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = PracelySpacing.sm),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .semantics(mergeDescendants = true) { }
                .padding(horizontal = PracelySpacing.sm, vertical = PracelySpacing.xs)
                .graphicsLayer { alpha = fade.value },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconText(
                icon = Icons.Outlined.Check,
                text = PrivacyCopy.LAST_REFRESHED,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (showJustNow) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = when {
                    showJustNow -> "just now"
                    relative != null -> relative
                    else -> "Not yet"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = PrivacyCopy.PRIVATE_STORED,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeRecentActivity(
    shipments: List<Shipment>,
    courierName: (CourierId) -> String,
) {
    if (shipments.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = "Recent activity",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        shipments.forEach { shipment ->
            val whenText = formatShortRelativeAgo(
                shipment.lastRefreshedAtEpochMillis ?: shipment.updatedAtEpochMillis,
            ) ?: "recently"
            val status = HomeCardCopy.statusLine(shipment.status)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { }
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CourierLogo(courierId = shipment.courierId, size = 28.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val merchantName = shipment.merchantId?.let { MerchantRegistry.find(it)?.displayName }
                    if (merchantName != null) {
                        Text(
                            text = merchantName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = courierName(shipment.courierId),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (merchantName != null) FontWeight.Normal else FontWeight.Medium,
                        color = if (merchantName != null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$status · $whenText",
                        style = MaterialTheme.typography.bodySmall,
                        color = shipmentStatusColor(shipment.status),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Shopping-first browsing: Beauty, Fashion, Groceries… — not courier names.
 * Merchant enrichment, not merchant navigation: chips only list categories the
 * user actually has, with live counts, sorted by volume.
 */
@Composable
private fun CategoryRow(
    counts: Map<ShoppingCategory, Int>,
    selected: ShoppingCategory?,
    onSelect: (ShoppingCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            // Inside the scroll, so chips slide to the screen edge instead of being cut off.
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("All") },
            modifier = Modifier.heightIn(min = PracelySpacing.touchTarget),
            colors = homeFilterChipColors(),
            border = homeFilterChipBorder(selected = selected == null),
        )
        counts.entries
            .sortedByDescending { it.value }
            .forEach { (category, count) ->
                val isSelected = selected == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(if (isSelected) null else category) },
                    label = { Text("${category.displayLabel()} ($count)") },
                    modifier = Modifier.heightIn(min = PracelySpacing.touchTarget),
                    colors = homeFilterChipColors(),
                    border = homeFilterChipBorder(selected = isSelected),
                )
            }
    }
}

@Composable
private fun NoMatchesState(query: String, category: ShoppingCategory?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "No matches",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                query.isNotBlank() -> "Nothing matches \"$query\" here."
                category != null -> "No ${category.displayLabel().lowercase()} deliveries in this tab."
                else -> "Nothing matches the current filters."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FilterRow(
    selected: ShipmentFilter,
    counts: ShipmentCounts,
    onSelect: (ShipmentFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            // Inside the scroll, so chips slide to the screen edge instead of being cut off.
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
    ) {
        FilterChipWithCount(
            selected = selected == ShipmentFilter.ACTIVE,
            onClick = { onSelect(ShipmentFilter.ACTIVE) },
            label = "Active",
            count = counts.active,
        )
        FilterChipWithCount(
            selected = selected == ShipmentFilter.COMPLETED,
            onClick = { onSelect(ShipmentFilter.COMPLETED) },
            label = "Completed",
            count = counts.completed,
        )
        FilterChipWithCount(
            selected = selected == ShipmentFilter.FAVORITES,
            onClick = { onSelect(ShipmentFilter.FAVORITES) },
            label = "Favorites",
            count = counts.favorites,
        )
        FilterChipWithCount(
            selected = selected == ShipmentFilter.ARCHIVED,
            onClick = { onSelect(ShipmentFilter.ARCHIVED) },
            label = "Archive",
            count = counts.archived,
        )
    }
}

@Composable
private fun FilterChipWithCount(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    count: Int,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = if (count > 0) "$label ($count)" else label,
                style = MaterialTheme.typography.labelLarge,
            )
        },
        modifier = Modifier.heightIn(min = PracelySpacing.touchTarget),
        colors = homeFilterChipColors(),
        border = homeFilterChipBorder(selected = selected),
    )
}

@Composable
private fun homeFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
)

@Composable
private fun homeFilterChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    selectedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    disabledSelectedBorderColor = Color.Transparent,
    borderWidth = 0.5.dp,
    selectedBorderWidth = 0.dp,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShipmentCard(
    shipment: Shipment,
    courierName: String,
    isRefreshing: Boolean,
    refreshStaggerIndex: Int = 0,
    highlightQuery: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val inferredTitle = packageDisplayTitle(shipment, courierName)
    val merchant = shipment.merchantId?.let(MerchantRegistry::find)
    val merchantName = merchant?.displayName
    val userProduct = shipment.title?.trim()?.takeIf {
        it.isNotEmpty() &&
            !com.pracely.domain.intelligence.PackageIntelligence.looksLikeFacilityJargon(it) &&
            !com.pracely.domain.intelligence.PackageIntelligence.looksLikeGenericPlaceholder(it)
    }
    // Merchant first when known; product name as the second line.
    val headline = merchantName ?: inferredTitle
    val productLine = when {
        merchantName != null && userProduct != null -> userProduct
        merchantName != null &&
            inferredTitle != merchantName &&
            !inferredTitle.contains(merchantName, ignoreCase = true) -> inferredTitle
        else -> null
    }
    val snapshot = remember(shipment.status, shipment.lastKnownLocation) {
        HomeCardCopy.snapshot(shipment.status, shipment.lastKnownLocation)
    }
    val overdue = remember(shipment.status, shipment.etaEpochMillis) {
        HomeCardCopy.overdueLine(shipment.status, shipment.etaEpochMillis)
    }
    val isArchived = shipment.archivedAtEpochMillis != null
    val kind = shipment.packageKind()
    val statusColor = shipmentStatusColor(shipment.status)
    val trackingId = shipment.trackingNumber.value
    val clipboard = LocalClipboardManager.current

    var refreshLive by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing, refreshStaggerIndex) {
        if (isRefreshing) {
            delay(refreshStaggerIndex * 90L)
            refreshLive = true
        } else {
            delay(refreshStaggerIndex * 35L)
            refreshLive = false
        }
    }

    // Only composed while refreshing, so idle cards schedule no frames.
    val live = if (refreshLive) refreshBreath() else 0f
    val floatY = (sin(live * PI).toFloat()) * 2.2f
    val liveScale = 1f + live * 0.018f
    val liveTilt = (live - 0.5f) * 1.4f
    PracelyCard(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (isArchived) stateDescription = "Archived"
            }
            .graphicsLayer {
                translationY = floatY
                rotationZ = if (refreshLive) liveTilt else 0f
                scaleX = liveScale
                scaleY = liveScale
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PackageKindAvatar(
                kind = kind,
                size = 40.dp,
                tint = statusColor,
                modifier = Modifier.graphicsLayer {
                    val pulse = if (refreshLive) 1f + live * 0.06f else 1f
                    scaleX = pulse
                    scaleY = pulse
                },
            )
            Spacer(Modifier.width(PracelySpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                val matchColor = MaterialTheme.colorScheme.primary
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (highlightQuery.isNullOrBlank()) {
                            AnnotatedString(headline)
                        } else {
                            highlightQueryMatch(headline, highlightQuery, matchColor)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (shipment.isFavorite) {
                        Spacer(Modifier.width(PracelySpacing.xxs))
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Favorite",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (productLine != null) {
                    Text(
                        text = if (highlightQuery.isNullOrBlank()) {
                            AnnotatedString(productLine)
                        } else {
                            highlightQueryMatch(productLine, highlightQuery, matchColor)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CourierLogo(courierId = shipment.courierId, size = 14.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (highlightQuery.isNullOrBlank()) {
                            AnnotatedString(courierName)
                        } else {
                            highlightQueryMatch(courierName, highlightQuery, matchColor)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (snapshot.showReturningBadge) {
            Spacer(Modifier.height(PracelySpacing.xxs))
            ReturningBadge()
        }

        Spacer(Modifier.height(PracelySpacing.xxs))
        Text(
            text = snapshot.statusLine,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // Slipped ETA sits under status — never jammed into the courier line.
        overdue?.let { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The courier didn't answer last time, so say how old this status is.
        failedRefreshLine(shipment)?.let { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        snapshot.locationLine?.let { place ->
            Text(
                text = place,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(PracelySpacing.xxs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = trackingId,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = { clipboard.setText(AnnotatedString(trackingId)) },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy tracking number",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        MiniJourneyRail(status = shipment.status)
    }
}

@Composable
private fun ReturningBadge() {
    val purple = shipmentStatusColor(CanonicalStatus.RETURN_IN_PROGRESS)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = purple.copy(alpha = 0.18f),
    ) {
        Text(
            text = "Returning",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = purple,
            modifier = Modifier.padding(horizontal = PracelySpacing.xs, vertical = PracelySpacing.xxs),
        )
    }
}

@Composable
private fun HomeEmptyState(
    filter: ShipmentFilter,
    onAddClick: () -> Unit,
) {
    when (filter) {
        ShipmentFilter.COMPLETED -> PracelyEmptyState(
            title = "No completed deliveries",
            message = "Delivered and returned packages will show up here.",
        )
        ShipmentFilter.FAVORITES -> PracelyEmptyState(
            title = "No favorites yet",
            message = "Swipe right on a shipment (or star it) to pin it here.",
        )
        ShipmentFilter.ARCHIVED -> PracelyEmptyState(
            title = "Archive is empty",
            message = "Swipe left to archive finished packages. Search still finds them.",
        )
        else -> ActiveEmptyState(onAddClick = onAddClick)
    }
}

@Composable
private fun ActiveEmptyState(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PracelySpacing.lg)
            .padding(top = 52.dp, bottom = PracelySpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Inventory2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(14.dp),
        )
        Spacer(Modifier.height(PracelySpacing.sm))
        Text(
            text = "Nothing to track yet",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Paste a tracking number\nor share an SMS to Pracely",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(PracelySpacing.sm))
        Surface(
            onClick = onAddClick,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.sizeIn(minHeight = PracelySpacing.touchTarget),
        ) {
            Text(
                text = "Track Package",
                modifier = Modifier.padding(
                    horizontal = PracelySpacing.lg,
                    vertical = PracelySpacing.sm,
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

private const val HOME_PRIVACY_URL =
    "https://santhoshse7en.github.io/pracely-pages/privacy/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomePrivacySheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = PracelyIcons.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Privacy, by design",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Your delivery history stays on your phone.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            PrivacyCopy.DATA_FLOWS.forEach { fact ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = fact.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = fact.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            PrivacyCheckLine("No account or cloud history")
            PrivacyCheckLine("No ads or analytics")
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = {
                    PracelyBrowser.openUrl(context, HOME_PRIVACY_URL)
                },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) {
                IconText(
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    iconAtEnd = true,
                    text = "Learn more",
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Built for Android, not for advertisers.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Got it")
            }
        }
    }
}

@Composable
private fun PrivacyCheckLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackageActionsSheet(
    shipment: Shipment,
    courierName: String,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val archived = shipment.archivedAtEpochMillis != null
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = packageDisplayTitle(shipment, courierName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ListItem(
                headlineContent = { Text("Rename") },
                leadingContent = {
                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onRename),
            )
            ListItem(
                headlineContent = {
                    Text(if (shipment.isFavorite) "Remove favorite" else "Favorite")
                },
                leadingContent = {
                    Icon(
                        if (shipment.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable(onClick = onFavorite),
            )
            ListItem(
                headlineContent = { Text("Share") },
                leadingContent = { Icon(Icons.Outlined.Share, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onShare),
            )
            ListItem(
                headlineContent = { Text(if (archived) "Restore" else "Archive") },
                leadingContent = {
                    Icon(
                        if (archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable(onClick = onArchive),
            )
            ListItem(
                headlineContent = {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                },
                leadingContent = {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                modifier = Modifier.clickable(onClick = onDelete),
            )
        }
    }
}

@Composable
private fun HomeRenameDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(currentTitle) { mutableStateOf(currentTitle) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Name this package") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("Package name") },
                placeholder = { Text("e.g. Bluetooth Speaker") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onConfirm(value.trim()) },
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
