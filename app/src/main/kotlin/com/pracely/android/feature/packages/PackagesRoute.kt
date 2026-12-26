package com.pracely.android.feature.packages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.pracely.core.ui.component.ChipRow
import com.pracely.core.ui.component.ChoiceChip
import com.pracely.core.ui.component.PracelyEmptyState
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.Rule
import com.pracely.core.ui.component.SlowLoading
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.domain.merchant.displayLabel
import com.pracely.domain.model.Shipment
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentFilter

/** Every package ever followed: search on top, then a way to narrow it down. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackagesRoute(
    onBack: () -> Unit,
    onPackage: (String) -> Unit,
    /** Opened to search, so the keyboard is up at once. */
    startTyping: Boolean,
    modifier: Modifier = Modifier,
    selectedPackageId: String? = null,
    windowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    viewModel: PackagesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shipments = viewModel.shipments.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }
    val packages = rememberPackageListState(viewModel::courierName, viewModel::isWebsiteOnly, viewModel::perform)
    val focus = remember { FocusRequester() }
    var focusWanted by rememberSaveable { mutableStateOf(startTyping) }
    LaunchedEffect(Unit) {
        if (focusWanted) focus.requestFocus()
        focusWanted = false
    }
    PackageListOverlays(packages, viewModel.undoOffers, snackbar)

    Scaffold(
        modifier = modifier,
        contentWindowInsets = windowInsets,
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
        topBar = {
            TopAppBar(
                title = { SearchField(uiState.query, viewModel::setQuery, Modifier.focusRequester(focus)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            ReadableColumn { Narrowing(uiState, viewModel) }
            PackageResults(uiState, shipments, packages, viewModel, selectedPackageId, onPackage)
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Search all packages", maxLines = 1) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun Narrowing(uiState: PackagesUiState, viewModel: PackagesViewModel) {
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val categories by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val couriers by viewModel.couriers.collectAsStateWithLifecycle()
    Column {
        ChipRow {
            items(shownFilters) { filter ->
                ChoiceChip(
                    label = filter.label(),
                    count = counts?.of(filter),
                    selected = uiState.filter == filter,
                    onClick = { viewModel.setFilter(filter) },
                )
            }
        }
        // One category would only repeat "All".
        val shownCategories = categories.keys.takeIf { it.size > 1 }.orEmpty().toList()
        val shownCouriers = couriers.takeIf { uiState.query.isBlank() }.orEmpty()
        if (shownCategories.isNotEmpty() || shownCouriers.isNotEmpty()) {
            ChipRow {
                items(shownCategories) { category ->
                    val selected = uiState.category == category
                    ChoiceChip(
                        label = category.displayLabel(),
                        selected = selected,
                        onClick = { viewModel.setCategory(category.takeUnless { selected }) },
                    )
                }
                items(shownCouriers) { name ->
                    ChoiceChip(label = name, selected = false, onClick = { viewModel.setQuery(name) })
                }
            }
        }
        val found by viewModel.resultCount.collectAsStateWithLifecycle()
        found?.takeIf { it > 0 }?.let {
            Text(
                if (it == 1) "1 package" else "$it packages",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.xs)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun PackageResults(
    uiState: PackagesUiState,
    shipments: LazyPagingItems<Shipment>,
    packages: PackageListState,
    viewModel: PackagesViewModel,
    selectedPackageId: String?,
    onPackage: (String) -> Unit,
) {
    val refresh = shipments.loadState.refresh
    when {
        shipments.itemCount > 0 -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = PracelySpacing.xxl),
        ) {
            packageRows(uiState.query, shipments, packages, selectedPackageId, onPackage)
        }
        refresh is LoadState.Loading || !shipments.loadState.append.endOfPaginationReached -> SlowLoading()
        else -> ReadableColumn { NothingFound(uiState, onSearchAll = viewModel::clearFilters) }
    }
}

private fun LazyListScope.packageRows(
    query: String,
    shipments: LazyPagingItems<Shipment>,
    packages: PackageListState,
    selectedPackageId: String?,
    onPackage: (String) -> Unit,
) {
    items(shipments.itemCount, key = shipments.itemKey { it.id.value }) { index ->
        val shipment = shipments[index] ?: return@items
        ReadableColumn {
            Column {
                if (index > 0) {
                    Rule(
                        Modifier.padding(
                            start = PracelySpacing.screen + PracelySpacing.leadingColumn,
                            end = PracelySpacing.screen,
                        ),
                    )
                }
                SwipeablePackage(shipment, packages, { onPackage(shipment.id.value) }) { row, onClick, onHold ->
                    PackageRow(
                        shipment = shipment,
                        courierName = packages.courierName(shipment.courierId),
                        websiteOnly = packages.isWebsiteOnly(shipment.courierId),
                        onClick = onClick,
                        onLongClick = onHold,
                        modifier = row,
                        highlight = query,
                        selected = shipment.id.value == selectedPackageId,
                    )
                }
            }
        }
    }
    item(key = "end") { Spacer(Modifier.navigationBarsPadding()) }
}

@Composable
private fun NothingFound(uiState: PackagesUiState, onSearchAll: () -> Unit) {
    val query = uiState.query.trim()
    when {
        query.isNotEmpty() -> PracelyEmptyState(
            title = "No match for “$query”",
            message = "Try a shop, a courier, a place or part of the tracking number.",
            actionLabel = "Search all packages".takeIf { uiState.isNarrowed },
            onAction = onSearchAll,
        )
        uiState.category != null -> PracelyEmptyState(
            title = "Nothing here",
            message = "No ${uiState.category.displayLabel().lowercase()} packages in ${uiState.filter.label()}.",
            actionLabel = "Show all packages",
            onAction = onSearchAll,
        )
        else -> PracelyEmptyState(title = uiState.filter.emptyTitle(), message = uiState.filter.emptyMessage())
    }
}

private val shownFilters =
    listOf(ShipmentFilter.ALL, ShipmentFilter.COMPLETED, ShipmentFilter.FAVORITES, ShipmentFilter.ARCHIVED)

private fun ShipmentFilter.label(): String = when (this) {
    ShipmentFilter.ALL -> "All"
    ShipmentFilter.ACTIVE -> "On the way"
    ShipmentFilter.COMPLETED -> "Finished"
    ShipmentFilter.FAVORITES -> "Favorites"
    ShipmentFilter.ARCHIVED -> "Archived"
}

private fun ShipmentFilter.emptyTitle(): String = when (this) {
    ShipmentFilter.ALL -> "No packages yet"
    ShipmentFilter.ACTIVE -> "Nothing on the way"
    ShipmentFilter.COMPLETED -> "Nothing finished yet"
    ShipmentFilter.FAVORITES -> "No favorites yet"
    ShipmentFilter.ARCHIVED -> "Nothing archived"
}

private fun ShipmentFilter.emptyMessage(): String? = when (this) {
    ShipmentFilter.COMPLETED -> "Packages come here once they are delivered, returned or cancelled."
    ShipmentFilter.FAVORITES -> "Hold a package and choose Add to favorites. Favorites are never deleted automatically."
    ShipmentFilter.ARCHIVED -> "Swipe a package left to archive it. It stops updating and stays on this phone."
    else -> null
}

private fun ShipmentCounts.of(filter: ShipmentFilter): Int = when (filter) {
    ShipmentFilter.ALL -> active + completed + archived
    ShipmentFilter.ACTIVE -> active
    ShipmentFilter.COMPLETED -> completed
    ShipmentFilter.FAVORITES -> favorites
    ShipmentFilter.ARCHIVED -> archived
}
