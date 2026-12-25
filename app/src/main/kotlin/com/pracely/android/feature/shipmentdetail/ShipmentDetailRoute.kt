package com.pracely.android.feature.shipmentdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.ui.component.CourierPickerSheet
import com.pracely.android.ui.component.RenamePackageDialog
import com.pracely.android.ui.format.failedRefreshLine
import com.pracely.android.ui.format.formatEventTime
import com.pracely.android.ui.format.formatShortRelativeAgo
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.android.ui.share.SUPPORT_EMAIL
import com.pracely.android.ui.share.packageTimelineText
import com.pracely.android.ui.share.shareText
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.IconText
import com.pracely.core.ui.component.JourneyMilestoneRail
import com.pracely.core.ui.component.PackageKindAvatar
import com.pracely.core.ui.component.courierBrand
import com.pracely.core.ui.component.rememberIdleMotion
import com.pracely.core.ui.component.shipmentStatusColor
import com.pracely.core.ui.component.statusAtmosphere
import com.pracely.core.ui.component.statusVisual
import com.pracely.core.ui.component.timelineIcon
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.domain.copy.ArrivalCopy
import com.pracely.domain.copy.JourneySummaryCopy
import com.pracely.domain.copy.JourneySummaryKind
import com.pracely.domain.copy.JourneySummaryLine
import com.pracely.domain.copy.PackageStatusHero
import com.pracely.domain.copy.PackageStatusHeroCopy
import com.pracely.domain.copy.PrivacyCopy
import com.pracely.domain.copy.ScanChipTone
import com.pracely.domain.copy.ScanStatusChip
import com.pracely.domain.copy.ScanStatusChipCopy
import com.pracely.domain.copy.ScanStoryTranslator
import com.pracely.domain.intelligence.EventSignal
import com.pracely.domain.intelligence.ReturnInsightBuilder
import com.pracely.domain.intelligence.ShipmentIntelligence
import com.pracely.domain.journey.JourneyPath
import com.pracely.domain.journey.JourneyPathBuilder
import com.pracely.domain.journey.JourneyStopKind
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.canUnmarkDelivered
import com.pracely.domain.model.displayLabel
import com.pracely.domain.model.packageKind
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShipmentDetailRoute(
    onBack: () -> Unit,
    viewModel: ShipmentDetailViewModel = hiltViewModel(),
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val refreshPolicy by viewModel.refreshPolicy.collectAsStateWithLifecycle()
    val notificationBlock by viewModel.notificationBlock.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showRenameDialog by remember { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }
    var showCourierSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var scansExpanded by remember { mutableStateOf(false) }
    var journeySummaryExpanded by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.consumeMessage()
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSystemNotifications()
        onPauseOrDispose { }
    }

    val atmosphereTarget = detail?.shipment?.status?.let { statusAtmosphere(it) }
    val atmosphereTop by animateColorAsState(
        targetValue = atmosphereTarget?.top ?: MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "atmosphereTop",
    )
    val atmosphereMid by animateColorAsState(
        targetValue = atmosphereTarget?.mid ?: MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "atmosphereMid",
    )
    val surface = MaterialTheme.colorScheme.surface

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = atmosphereTop.copy(alpha = 0.92f),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = viewModel::toggleFavorite) {
                        val favorite = detail?.shipment?.isFavorite == true
                        Icon(
                            imageVector = if (favorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (favorite) "Remove from favorites" else "Add to favorites",
                            tint = if (favorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                        }
                        val shipmentForMenu = detail?.shipment
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                onClick = {
                                    showOverflowMenu = false
                                    showRenameDialog = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Edit, contentDescription = null)
                                },
                            )
                            if (shipmentForMenu != null) {
                                val archived = shipmentForMenu.archivedAtEpochMillis != null
                                DropdownMenuItem(
                                    text = { Text(if (archived) "Restore from archive" else "Archive") },
                                    onClick = {
                                        showOverflowMenu = false
                                        if (archived) {
                                            viewModel.unarchiveShipment()
                                        } else {
                                            viewModel.archiveShipment(onBack)
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Inventory2, contentDescription = null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Change courier") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCourierSheet = true
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy tracking ID") },
                                    onClick = {
                                        showOverflowMenu = false
                                        clipboard.setText(
                                            AnnotatedString(shipmentForMenu.trackingNumber.value),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                                    },
                                )
                                viewModel.websiteUrl()?.let { url ->
                                    DropdownMenuItem(
                                        text = { Text("Open courier website") },
                                        onClick = {
                                            showOverflowMenu = false
                                            PracelyBrowser.openUrl(context, url)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = null,
                                            )
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Report a problem") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showReportDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Flag, contentDescription = null)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDeleteDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val shipment = detail?.shipment
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to atmosphereTop,
                            0.42f to atmosphereMid,
                            1f to surface,
                        ),
                    ),
                ),
        ) {
            if (shipment == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val eventsChronological = detail?.events.orEmpty()
                val eventsNewestFirst = eventsChronological.asReversed()
                val websiteOnly = viewModel.isWebsiteOnlyCourier()
                val websiteFallback = websiteOnly && eventsChronological.isEmpty()
                val redirectPhase = uiState.redirectPhase
                val redirectNumber = shipment.successorTrackingNumber?.value
                    ?: uiState.redirectTrackingNumber
                // Hide journey only while switching — keep old AWB timeline visible
                // until the user taps Continue on the redirect card.
                val isRedirectHandoff = redirectPhase != RedirectHandoffPhase.None
                val showRedirectCard = redirectNumber != null && (
                    shipment.successorTrackingNumber != null || isRedirectHandoff
                    )
                val journey = remember(eventsChronological, shipment.status) {
                    JourneyPathBuilder.build(
                        locationsChronological = eventsChronological.mapNotNull { it.location },
                        status = shipment.status,
                    )
                }
                val summaryLines = remember(
                    journey,
                    eventsChronological,
                    shipment.successorTrackingNumber,
                    shipment.previousTrackingNumber,
                ) {
                    JourneySummaryCopy.lines(
                        path = journey,
                        events = eventsChronological,
                        trackingNumberChanged = shipment.successorTrackingNumber != null ||
                            shipment.previousTrackingNumber != null,
                    )
                }
                val statusHero = remember(
                    journey,
                    shipment.status,
                    shipment.etaEpochMillis,
                    websiteFallback,
                ) {
                    if (websiteFallback) {
                        null
                    } else {
                        PackageStatusHeroCopy.forShipment(
                            path = journey,
                            status = shipment.status,
                            etaEpochMillis = shipment.etaEpochMillis,
                        )
                    }
                }
                val currentReachedAt = remember(journey, eventsChronological) {
                    val current = journey.stops.firstOrNull { it.isCurrent } ?: return@remember null
                    eventsChronological.asReversed().firstOrNull { event ->
                        val loc = event.location?.trim().orEmpty()
                        loc.isNotEmpty() && (
                            loc.equals(current.rawLocation, ignoreCase = true) ||
                                loc.equals(current.label, ignoreCase = true)
                            )
                    }?.eventTimeEpochMillis
                }
                val enter = remember { Animatable(0f) }
                LaunchedEffect(shipment.id) {
                    enter.snapTo(0f)
                    enter.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .graphicsLayer {
                            alpha = enter.value
                            translationY = (1f - enter.value) * 18f
                        },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    item(key = "hero") {
                        HeroSection(
                            shipment = shipment,
                            events = eventsChronological,
                            journey = journey,
                            courierName = viewModel.courierDisplayName(),
                            isRefreshing = uiState.isRefreshing,
                            websiteOnly = websiteFallback,
                            redirectHandoff = isRedirectHandoff,
                            onRenameClick = { showRenameDialog = true },
                        )
                    }

                    if (!isRedirectHandoff && !websiteFallback) {
                        ReturnInsightBuilder.build(
                            status = shipment.status,
                            events = eventsChronological.map { EventSignal(it.status, it.description) },
                            etaEpochMillis = shipment.etaEpochMillis,
                        )?.let { returnInsight ->
                            item(key = "return-reason") {
                                ReturnReasonCard(
                                    insight = returnInsight,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                            }
                        }
                    }

                    redirectNumber?.takeIf { showRedirectCard }?.let { number ->
                        item(key = "redirect-handoff") {
                            RedirectHandoffCard(
                                newTrackingNumber = number,
                                phase = redirectPhase,
                                onContinue = viewModel::continueTrackingSuccessor,
                            )
                        }
                    }

                    if (!isRedirectHandoff && websiteFallback) {
                        item(key = "website-live") {
                            WebsiteLiveStatusCard(
                                courierName = viewModel.courierDisplayName(),
                                websiteUrl = viewModel.websiteUrl(),
                            )
                        }
                    } else if (!isRedirectHandoff && shipment.lastErrorCode == "unsupported") {
                        item(key = "error") {
                            FriendlyErrorCard(
                                courierName = viewModel.courierDisplayName(),
                                lastUpdated = null,
                            )
                        }
                    } else if (!isRedirectHandoff) {
                        failedRefreshLine(shipment)?.let { lastUpdated ->
                            item(key = "error") {
                                FriendlyErrorCard(
                                    courierName = viewModel.courierDisplayName(),
                                    lastUpdated = lastUpdated,
                                    onReport = { showReportDialog = true },
                                )
                            }
                        }
                    }

                    if (!isRedirectHandoff) {
                        statusHero?.let { hero ->
                            item(key = "status-hero") {
                                PackageStatusHeroCard(
                                    hero = hero,
                                    accent = statusVisual(shipment.status).color,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                            }
                        }
                    }

                    if (!isRedirectHandoff && summaryLines.isNotEmpty()) {
                        item(key = "journey-summary") {
                            JourneySummaryCard(
                                lines = summaryLines,
                                expanded = journeySummaryExpanded,
                                onToggle = { journeySummaryExpanded = !journeySummaryExpanded },
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    }

                    if (!isRedirectHandoff && !websiteFallback) {
                        item(key = "journey") {
                            JourneyPanel(
                                path = journey,
                                accent = statusVisual(shipment.status).color,
                                courierName = viewModel.courierDisplayName(),
                                lastRefreshedAt = shipment.lastRefreshedAtEpochMillis,
                                currentReachedAt = currentReachedAt,
                                modifier = Modifier.padding(top = 20.dp),
                            )
                        }
                    }

                    if (!isRedirectHandoff) {
                        item(key = "scans-header") {
                            Spacer(Modifier.height(20.dp))
                            if (eventsNewestFirst.isEmpty()) {
                                if (!websiteFallback) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = "Waiting for the first scan",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "As soon as ${viewModel.courierDisplayName()} updates your " +
                                                    "shipment, every scan will show up here.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                ScanHistoryHeader(
                                    scanCount = eventsNewestFirst.size,
                                    expanded = scansExpanded,
                                    onToggle = { scansExpanded = !scansExpanded },
                                    isReturnJourney = journey.isReturnJourney,
                                )
                            }
                        }
                    }

                    if (!isRedirectHandoff && eventsNewestFirst.isNotEmpty()) {
                        item(key = "scans-body") {
                            CollapsibleScanHistory(expanded = scansExpanded) {
                                Spacer(Modifier.height(8.dp))
                                val groups = remember(eventsNewestFirst) {
                                    groupScansByDay(eventsNewestFirst)
                                }
                                groups.forEach { group ->
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                                    )
                                    group.events.forEach { event ->
                                        val globalIndex = eventsNewestFirst.indexOf(event)
                                        TimelineNode(
                                            event = event,
                                            nextLocation = eventsNewestFirst
                                                .getOrNull(globalIndex - 1)
                                                ?.location,
                                            isFirst = globalIndex == 0,
                                            isLast = globalIndex == eventsNewestFirst.lastIndex,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isRedirectHandoff) {
                        item(key = "actions") {
                            ActionsSection(
                                shipment = shipment,
                                eventsNewestFirst = eventsNewestFirst,
                                courierName = viewModel.courierDisplayName(),
                                websiteOnly = websiteOnly,
                                websiteUrl = viewModel.websiteUrl(),
                                canUnmarkDelivered = detail?.canUnmarkDelivered() == true,
                                onMarkDelivered = viewModel::markDelivered,
                                onUnmarkDelivered = viewModel::unmarkDelivered,
                            )
                        }
                    }

                    if (!isRedirectHandoff) {
                        item(key = "preferences") {
                            PackagePreferencesCard(
                                shipment = shipment,
                                websiteOnly = websiteOnly,
                                notificationBlock = notificationBlock,
                                onEditNote = { showNoteDialog = true },
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                modifier = Modifier.padding(top = 16.dp),
                            )
                        }
                    }

                    if (!isRedirectHandoff) {
                        item(key = "courier") {
                            CourierCard(
                                courierName = viewModel.courierDisplayName(),
                                websiteUrl = viewModel.websiteUrl(),
                                shipment = shipment,
                                refreshPolicy = refreshPolicy,
                                websiteOnly = websiteOnly,
                            )
                        }
                    }

                    item(key = "detail-footer") {
                        DetailPrivacyFooter(
                            lastRefreshedAt = shipment.lastRefreshedAtEpochMillis,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }

                    item(key = "bottom-space") { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }

    if (showCourierSheet) {
        CourierPickerSheet(
            couriers = viewModel.couriers,
            selectedId = detail?.shipment?.courierId,
            onSelect = { id ->
                showCourierSheet = false
                viewModel.changeCourier(id)
            },
            onDismiss = { showCourierSheet = false },
        )
    }

    if (showRenameDialog) {
        val shipment = detail?.shipment
        RenamePackageDialog(
            currentTitle = shipment?.let {
                packageDisplayTitle(it, viewModel.courierDisplayName())
            }.orEmpty(),
            onDismiss = { showRenameDialog = false },
            onConfirm = { newTitle ->
                viewModel.rename(newTitle.ifBlank { null })
                showRenameDialog = false
            },
        )
    }

    val noteShipment = detail?.shipment
    if (showNoteDialog && noteShipment != null) {
        NoteDialog(
            currentNote = noteShipment.notes.orEmpty(),
            onDismiss = { showNoteDialog = false },
            onConfirm = { note ->
                viewModel.updateNotes(note)
                showNoteDialog = false
            },
        )
    }

    detail?.shipment?.takeIf { showReportDialog }?.let { shipment ->
        ProblemReportDialog(
            shipment = shipment,
            courierName = viewModel.courierDisplayName(),
            onDismiss = { showReportDialog = false },
            onNoEmailApp = {
                scope.launch { snackbar.showSnackbar("No email app found. Write to $SUPPORT_EMAIL") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete shipment?") },
            text = {
                Text("This permanently removes the shipment and its timeline from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteShipment(onBack)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HeroSection(
    shipment: Shipment,
    events: List<TrackingEvent>,
    journey: JourneyPath,
    courierName: String,
    isRefreshing: Boolean,
    websiteOnly: Boolean = false,
    redirectHandoff: Boolean = false,
    onRenameClick: () -> Unit = {},
) {
    val visual = statusVisual(shipment.status)
    val insight = remember(shipment.status, events, shipment.successorTrackingNumber) {
        ShipmentIntelligence.detect(
            status = shipment.status,
            eventsChronological = events.map { EventSignal(it.status, it.description) },
            hasSuccessorAwb = shipment.successorTrackingNumber != null,
        )
    }
    val returnInsight = remember(shipment.status, events, shipment.etaEpochMillis) {
        ReturnInsightBuilder.build(
            status = shipment.status,
            events = events.map { EventSignal(it.status, it.description) },
            etaEpochMillis = shipment.etaEpochMillis,
        )
    }
    val title = packageDisplayTitle(shipment, courierName)
    val arrival = ArrivalCopy.forShipment(shipment.status, shipment.etaEpochMillis)
    val (dateHeadline, dateDetail) = when {
        websiteOnly -> null to null
        returnInsight != null ->
            returnInsight.estimatedReturn?.let { "Estimated to reach sender" to it } ?: (null to null)
        arrival != null -> arrival.headline to arrival.detail
        ArrivalCopy.isDateMissing(
            status = shipment.status,
            etaEpochMillis = shipment.etaEpochMillis,
            hasCourierUpdate = shipment.lastRefreshedAtEpochMillis != null,
        ) -> null to ArrivalCopy.NO_DATE
        else -> null to null
    }
    val brand = courierBrand(shipment.courierId)
    val statusLabel = when {
        websiteOnly -> "Live on $courierName website"
        else -> returnInsight?.headline ?: insight?.headline ?: shipment.status.displayLabel()
    }

    Column(modifier = Modifier.animateContentSize()) {
        FindMyRefreshAvatar(
            isRefreshing = isRefreshing,
            accent = visual.color,
            content = {
                PackageKindAvatar(
                    kind = shipment.packageKind(),
                    size = 64.dp,
                    tint = visual.color,
                    background = Color.Transparent,
                )
            },
        )
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onRenameClick)
                .padding(vertical = 2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit package name",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CourierLogo(courierId = shipment.courierId, size = 18.dp)
            Spacer(Modifier.size(6.dp))
            Text(
                text = brand.displayName.ifBlank { courierName },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(visual.color),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium.inPhoneFont(),
                color = visual.color,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (dateHeadline != null || dateDetail != null) {
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    dateHeadline?.let { headline ->
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    dateDetail?.let { detail ->
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (!websiteOnly) {
            (returnInsight?.detail ?: insight?.detail)?.let { detailText ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Tracking ID",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append(shipment.trackingNumber.value)
                shipment.previousTrackingNumber?.let {
                    append(" · was ${it.value}")
                }
                shipment.orderId?.let { append(" · Order $it") }
            },
            style = MaterialTheme.typography.titleSmall.inPhoneFont(),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!redirectHandoff && journeyStepIndexSafe(shipment.status)) {
            Spacer(Modifier.height(16.dp))
            JourneyMilestoneRail(
                status = shipment.status,
                accent = visual.color,
                compact = true,
            )
        }
        if (!redirectHandoff && journey.stops.size >= 2) {
            RouteChipRow(journey = journey, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

private fun journeyStepIndexSafe(status: CanonicalStatus): Boolean =
    status != CanonicalStatus.UNKNOWN &&
        status != CanonicalStatus.RETURN_IN_PROGRESS &&
        status != CanonicalStatus.RETURNED &&
        status != CanonicalStatus.LOST &&
        status != CanonicalStatus.CANCELLED

@Composable
private fun RedirectHandoffCard(
    newTrackingNumber: String,
    phase: RedirectHandoffPhase,
    onContinue: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = "Shipment redirected",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "This shipment has been assigned a new tracking number.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "New tracking number",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = newTrackingNumber,
                style = MaterialTheme.typography.headlineSmall.inPhoneFont(),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(14.dp))
            when (phase) {
                RedirectHandoffPhase.Connecting -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Connecting…",
                                style = MaterialTheme.typography.titleSmall.inPhoneFont(),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "We're fetching the latest journey.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                RedirectHandoffPhase.Waiting -> {
                    Text(
                        text = "Waiting for the courier to activate the new tracking number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "We'll retry automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = onContinue,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text("Try again", fontWeight = FontWeight.SemiBold)
                    }
                }
                RedirectHandoffPhase.None -> {
                    Text(
                        text = "We'll automatically switch to the new shipment and continue tracking it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Continue tracking")
                    }
                }
            }
        }
    }
}

@Composable
private fun FindMyRefreshAvatar(
    isRefreshing: Boolean,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
        if (isRefreshing) {
            val pulse by rememberIdleMotion(
                initialValue = 0.6f,
                targetValue = 1f,
                restingValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "detailPulse",
            )
            Canvas(modifier = Modifier.size(72.dp)) {
                drawCircle(
                    color = accent.copy(alpha = 0.4f * pulse),
                    radius = size.minDimension / 2f * (0.72f + 0.28f * pulse),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun WebsiteLiveStatusCard(
    courierName: String,
    websiteUrl: String?,
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            ) {
                IconText(
                    icon = Icons.Outlined.Language,
                    text = "Opens official courier website",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Check live status on $courierName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Pracely keeps this package saved on your phone. " +
                    "Open $courierName for the latest scans — then come back anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    websiteUrl?.let { PracelyBrowser.openUrl(context, it) }
                },
                enabled = websiteUrl != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Open $courierName website")
            }
        }
    }
}

/** [lastUpdated] is null when the courier only updates on its own website. */
@Composable
private fun FriendlyErrorCard(
    courierName: String,
    lastUpdated: String?,
    onReport: (() -> Unit)? = null,
) {
    val unsupported = lastUpdated == null
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (unsupported) {
                    "$courierName updates open on their website"
                } else {
                    "We couldn't get an update from $courierName"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (unsupported) {
                    "Live status for $courierName opens on their site for now. " +
                        "Your shipment stays saved in Pracely."
                } else {
                    "$lastUpdated. Try refreshing in a few minutes."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            onReport?.let {
                TextButton(
                    onClick = it,
                    // Lines the label up with the text above it.
                    contentPadding = PaddingValues(end = 12.dp),
                ) { Text("Report a problem") }
            }
        }
    }
}

@Composable
private fun ActionsSection(
    shipment: Shipment,
    eventsNewestFirst: List<TrackingEvent>,
    courierName: String,
    websiteOnly: Boolean,
    websiteUrl: String? = null,
    canUnmarkDelivered: Boolean,
    onMarkDelivered: () -> Unit,
    onUnmarkDelivered: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var shareMenuOpen by remember { mutableStateOf(false) }

    val compactPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    val title = packageDisplayTitle(shipment, courierName)

    Column(modifier = Modifier.padding(top = 20.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                OutlinedButton(
                    onClick = { shareMenuOpen = true },
                    contentPadding = compactPadding,
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share")
                }
                DropdownMenu(
                    expanded = shareMenuOpen,
                    onDismissRequest = { shareMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Share tracking link") },
                        onClick = {
                            shareMenuOpen = false
                            val link = websiteUrl
                                ?: "Tracking ${shipment.trackingNumber.value} via $courierName"
                            shareText(context, "$title\n$link", "Share tracking link")
                        },
                    )
                    // Without scans there is no timeline to share, only where the package stands.
                    val timelineLabel = if (eventsNewestFirst.isEmpty()) "Share status" else "Share timeline"
                    DropdownMenuItem(
                        text = { Text(timelineLabel) },
                        onClick = {
                            shareMenuOpen = false
                            shareText(
                                context,
                                packageTimelineText(shipment, courierName, eventsNewestFirst),
                                timelineLabel,
                            )
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Share tracking number") },
                        onClick = {
                            shareMenuOpen = false
                            shareText(context, shipment.trackingNumber.value, "Share tracking number")
                        },
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(shipment.trackingNumber.value))
                },
                contentPadding = compactPadding,
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy tracking number")
            }
        }
        if (shouldOfferMarkDelivered(shipment, websiteOnly)) {
            TextButton(onClick = onMarkDelivered, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Mark as delivered")
            }
        }
        if (canUnmarkDelivered) {
            TextButton(onClick = onUnmarkDelivered, modifier = Modifier.padding(top = 4.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Not delivered yet")
            }
        }
    }
}

/**
 * Manual override only when Pracely can't (or hasn't) confirmed delivery itself —
 * website-only couriers, never-refreshed packages, or long-stale live trackers.
 */
@Suppress("ReturnCount") // Guard clauses, one per rule.
private fun shouldOfferMarkDelivered(
    shipment: Shipment,
    websiteOnly: Boolean,
    now: Long = System.currentTimeMillis(),
): Boolean {
    if (shipment.status.isTerminal || shipment.manualDelivered) return false
    if (websiteOnly) return true
    if (shipment.lastErrorCode == "unsupported") return true
    val last = shipment.lastRefreshedAtEpochMillis ?: return true
    val staleMs = 48L * 60 * 60 * 1000
    return now - last >= staleMs
}

/**
 * Courier-first, always: the courier is the source of truth for this shipment,
 * so it gets an official, branded presence (and owns the "open website" action).
 */
@Composable
private fun CourierCard(
    courierName: String,
    websiteUrl: String?,
    shipment: Shipment,
    refreshPolicy: RefreshPolicy,
    websiteOnly: Boolean,
) {
    val context = LocalContext.current
    val arrival = ArrivalCopy.forShipment(shipment.status, shipment.etaEpochMillis)
    val updatedLine = remember(shipment.lastRefreshedAtEpochMillis) {
        formatShortRelativeAgo(shipment.lastRefreshedAtEpochMillis)?.let { ago ->
            if (ago == "just now") "Updated just now" else "Updated $ago"
        }
    }
    val nextRefreshLine = remember(
        shipment.lastRefreshedAtEpochMillis,
        refreshPolicy,
        websiteOnly,
        shipment.status,
    ) {
        nextRefreshHint(
            lastRefreshedAt = shipment.lastRefreshedAtEpochMillis,
            policy = refreshPolicy,
            websiteOnly = websiteOnly,
            isTerminal = shipment.status.isTerminal,
        )
    }

    Surface(
        onClick = {
            if (websiteUrl != null) {
                PracelyBrowser.openUrl(context, websiteUrl)
            }
        },
        enabled = websiteUrl != null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CourierLogo(courierId = shipment.courierId, size = 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = courierName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (arrival != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = arrival.sentence,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    updatedLine?.let { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    nextRefreshLine?.let { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (websiteUrl != null) {
                Spacer(Modifier.height(12.dp))
                IconText(
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    iconAtEnd = true,
                    text = "Open on $courierName",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun nextRefreshHint(
    lastRefreshedAt: Long?,
    policy: RefreshPolicy,
    websiteOnly: Boolean,
    isTerminal: Boolean,
    now: Long = System.currentTimeMillis(),
): String? {
    if (websiteOnly || isTerminal) return null
    val intervalMin = policy.intervalMinutes ?: return null
    if (lastRefreshedAt == null) return "Next refresh when you open or pull to refresh"
    val elapsedMin = ((now - lastRefreshedAt).coerceAtLeast(0L) / 60_000L)
    val remaining = (intervalMin - elapsedMin).coerceAtLeast(0L)
    return when {
        remaining <= 0L -> "Next refresh soon"
        remaining == 1L -> "Next refresh in 1 min"
        else -> "Next refresh in $remaining min"
    }
}

@Composable
private fun PackageStatusHeroCard(
    hero: PackageStatusHero,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.10f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            IconText(
                icon = Icons.Outlined.Place,
                text = hero.eyebrow,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = hero.place,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            hero.expectation?.let { expectation ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = expectation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun JourneySummaryCard(
    lines: List<JourneySummaryLine>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onToggle,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Journey summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.weight(1f))
                IconText(
                    icon = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    iconAtEnd = true,
                    text = if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    lines.forEach { line ->
                        IconText(
                            icon = journeySummaryIcon(line.kind),
                            text = line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                }
            }
            if (!expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = lines.take(3).joinToString(" · ") { it.text },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun journeySummaryIcon(kind: JourneySummaryKind): ImageVector = when (kind) {
    JourneySummaryKind.PICKED_UP -> Icons.Outlined.Inventory2
    JourneySummaryKind.AIR -> Icons.Outlined.Flight
    JourneySummaryKind.FACILITIES -> Icons.Outlined.Warehouse
    JourneySummaryKind.ATTEMPTS -> Icons.Outlined.LocalShipping
    JourneySummaryKind.NUMBER_CHANGED -> Icons.Outlined.SwapHoriz
    JourneySummaryKind.RETURNING -> PracelyIcons.Return
    JourneySummaryKind.DELIVERED -> Icons.Outlined.Home
}

@Composable
private fun DetailPrivacyFooter(
    lastRefreshedAt: Long?,
    modifier: Modifier = Modifier,
) {
    val updatedLine = remember(lastRefreshedAt) {
        formatShortRelativeAgo(lastRefreshedAt)?.let { ago ->
            if (ago == "just now") "Updated just now" else "Updated $ago"
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        updatedLine?.let { line ->
            IconText(
                icon = Icons.Outlined.Check,
                text = line,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconText(
            icon = Icons.Outlined.Lock,
            text = PrivacyCopy.DETAIL_FOOTER_TRUST,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimelineNode(
    event: TrackingEvent,
    nextLocation: String?,
    isFirst: Boolean,
    isLast: Boolean,
) {
    val story = ScanStoryTranslator.translate(
        status = event.status,
        description = event.description.ifBlank { event.status.displayLabel() },
        location = event.location,
        nextLocation = nextLocation,
    )
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    var showOriginal by remember(event.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = timelineIcon(event.status, event.location, event.description),
                contentDescription = null,
                tint = if (isFirst) {
                    shipmentStatusColor(event.status)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(if (isFirst) 24.dp else 20.dp),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(lineColor),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 22.dp)) {
            val chip = ScanStatusChipCopy.forEvent(event.status, event.description)
            if (chip != null) {
                ScanStatusChipView(chip = chip)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = story.title,
                style = MaterialTheme.typography.titleSmall.inPhoneFont(),
                fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isFirst) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            story.subtitle?.let { subtitle ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            formatEventTime(event.eventTimeEpochMillis)?.let { whenLabel ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = whenLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
            story.originalMessage?.let { original ->
                Spacer(Modifier.height(4.dp))
                IconText(
                    icon = if (showOriginal) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    iconAtEnd = true,
                    text = if (showOriginal) "Hide courier message" else "Original courier message",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(role = Role.Button) { showOriginal = !showOriginal }
                        .heightIn(min = PracelySpacing.touchTarget)
                        .wrapContentHeight(),
                )
                AnimatedVisibility(
                    visible = showOriginal,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Text(
                        text = original,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteChipRow(journey: JourneyPath, modifier: Modifier = Modifier) {
    val stops = journey.stops.filter {
        it.kind != JourneyStopKind.PICKED_UP && it.label != "Local Delivery"
    }
    if (stops.size < 2) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        stops.forEachIndexed { index, stop ->
            if (index > 0) {
                Icon(
                    imageVector = if (journey.isReturnJourney) {
                        Icons.AutoMirrored.Filled.ArrowBack
                    } else {
                        Icons.AutoMirrored.Filled.ArrowForward
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp),
                )
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = journeyStopIcon(stop.kind),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stop.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private data class ScanDayGroup(
    val label: String,
    val events: List<TrackingEvent>,
)

/** Groups newest-first scans under Today / Yesterday / date headers. */
private fun groupScansByDay(
    eventsNewestFirst: List<TrackingEvent>,
    now: Long = System.currentTimeMillis(),
): List<ScanDayGroup> {
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val dayFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.getDefault())
    val buckets = linkedMapOf<java.time.LocalDate, MutableList<TrackingEvent>>()
    eventsNewestFirst.forEach { event ->
        val day = event.eventTimeEpochMillis?.let {
            java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
        } ?: today
        buckets.getOrPut(day) { mutableListOf() }.add(event)
    }
    return buckets.map { (day, events) ->
        val label = when (day) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> day.format(dayFmt)
        }
        ScanDayGroup(label = label, events = events)
    }
}

@Composable
private fun ScanStatusChipView(chip: ScanStatusChip) {
    val (container, content) = when (chip.tone) {
        ScanChipTone.FACILITY, ScanChipTone.PICKED_UP, ScanChipTone.DELIVERED ->
            MaterialTheme.colorScheme.primaryContainer to
                MaterialTheme.colorScheme.onPrimaryContainer
        ScanChipTone.TRANSIT, ScanChipTone.OUT_FOR_DELIVERY, ScanChipTone.ADDRESS ->
            MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer
        ScanChipTone.ATTEMPT ->
            MaterialTheme.colorScheme.tertiaryContainer to
                MaterialTheme.colorScheme.onTertiaryContainer
        ScanChipTone.PROBLEM ->
            MaterialTheme.colorScheme.errorContainer to
                MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(shape = MaterialTheme.shapes.small, color = container) {
        Text(
            text = chip.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
