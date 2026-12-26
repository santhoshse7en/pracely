@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.home

import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pracely.android.feature.packages.FavoriteMark
import com.pracely.android.feature.packages.PackageListState
import com.pracely.android.feature.packages.PackageRow
import com.pracely.android.feature.packages.SwipeablePackage
import com.pracely.android.feature.packages.packageBoardLine
import com.pracely.android.feature.packages.packageHeadline
import com.pracely.android.feature.packages.packageRowTitle
import com.pracely.android.feature.packages.packageStatusColor
import com.pracely.android.ui.format.failedRefreshLine
import com.pracely.android.ui.format.formatShortRelativeAgo
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.component.Board
import com.pracely.core.ui.component.BoardCorner
import com.pracely.core.ui.component.BoardHeadlineText
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.RouteLine
import com.pracely.core.ui.component.Rule
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.theme.PracelyMotion
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.arrivals.ArrivalGroup
import com.pracely.domain.arrivals.DeliveryStep
import com.pracely.domain.arrivals.showsRoute
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment

data class Freshness(val refreshedAt: Long?, val isRefreshing: Boolean, val onRefresh: () -> Unit)

@Composable
fun HomeBoardList(
    board: HomeBoard,
    packages: PackageListState,
    listState: LazyListState,
    freshness: Freshness,
    navigation: HomeNavigation,
    selectedPackageId: String?,
) {
    val rows = BoardRows(packages, selectedPackageId, navigation.onPackage)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = PracelySpacing.lg),
    ) {
        when {
            board.total == 0 -> item(key = "first") { ReadableColumn { FirstPackage() } }
            board.lead == null -> item(key = "none") { ReadableColumn { NothingOnTheWay(board, packages) } }
            else -> {
                item(key = "header") { ReadableColumn { BoardHeader(board.onTheWay, freshness) } }
                item(key = board.lead.id.value) {
                    BoardItem {
                        LeadPackage(board.lead, board.leadGroup, packages, board.lead.id.value == selectedPackageId) {
                            navigation.onPackage(board.lead.id.value)
                        }
                    }
                }
            }
        }
        board.sections.forEach { section ->
            packageSection(
                title = section.group.headingAfter(board.leadGroup),
                shipments = section.shipments,
                underDay = section.group == ArrivalGroup.TODAY || section.group == ArrivalGroup.TOMORROW,
                rows = rows,
            )
        }
        if (board.justArrived.isNotEmpty()) {
            packageSection("Just arrived", board.justArrived, underDay = false, rows = rows)
        }
        if (board.total > 0) item(key = "more") { ReadableColumn { MoreRows(board, navigation) } }
    }
}

private val groupsNamedOnTheBoard =
    setOf(ArrivalGroup.OUT_FOR_DELIVERY, ArrivalGroup.NEEDS_ATTENTION, ArrivalGroup.TODAY, ArrivalGroup.TOMORROW)

/** "Also out for delivery" when the package on the board is too. */
private fun ArrivalGroup.headingAfter(leadGroup: ArrivalGroup?): String =
    if (this == leadGroup && this in groupsNamedOnTheBoard) "Also ${title.replaceFirstChar(Char::lowercase)}" else title

private class BoardRows(
    val packages: PackageListState,
    val selectedPackageId: String?,
    val onOpen: (String) -> Unit,
)

/** [underDay] when the heading already says the day, so the rows only need a time. */
private fun LazyListScope.packageSection(
    title: String,
    shipments: List<Shipment>,
    underDay: Boolean,
    rows: BoardRows,
) {
    item(key = title) {
        BoardItem { SectionHeading(title, Modifier.padding(horizontal = PracelySpacing.screen)) }
    }
    itemsIndexed(shipments, key = { _, shipment -> shipment.id.value }) { index, shipment ->
        BoardItem {
            Column {
                Rule(
                    Modifier
                        .padding(start = PracelySpacing.screen, end = PracelySpacing.screen)
                        .padding(start = if (index == 0) 0.dp else PracelySpacing.leadingColumn),
                )
                SwipeablePackage(shipment, rows.packages, onOpen = {
                    rows.onOpen(shipment.id.value)
                }) { row, onClick, onHold ->
                    PackageRow(
                        shipment = shipment,
                        courierName = rows.packages.courierName(shipment.courierId),
                        websiteOnly = rows.packages.isWebsiteOnly(shipment.courierId),
                        onClick = onClick,
                        onLongClick = onHold,
                        modifier = row,
                        selected = shipment.id.value == rows.selectedPackageId,
                        underDay = underDay,
                    )
                }
            }
        }
    }
}

/** Rows glide to their new place when a package moves from "Tomorrow" to "Out for delivery". */
@Composable
private fun LazyItemScope.BoardItem(content: @Composable () -> Unit) {
    ReadableColumn(
        Modifier.animateItem(PracelyMotion.effects(), PracelyMotion.spatial(), PracelyMotion.effects()),
        content,
    )
}

@Composable
private fun BoardHeader(onTheWay: Int, freshness: Freshness) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PracelySpacing.screen, end = PracelySpacing.xs, bottom = PracelySpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (onTheWay == 1) "1 package on the way" else "$onTheWay packages on the way",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            val ago = formatShortRelativeAgo(freshness.refreshedAt)
            Text(
                when {
                    freshness.isRefreshing -> "Asking the couriers…"
                    ago != null -> "Updated $ago"
                    else -> "Not updated yet"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = freshness.onRefresh, enabled = !freshness.isRefreshing) {
            if (freshness.isRefreshing) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
            }
        }
    }
}

/** The one package on the board: when, how far, what, where, who. */
@Composable
private fun LeadPackage(
    shipment: Shipment,
    group: ArrivalGroup?,
    packages: PackageListState,
    selected: Boolean,
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(BoardCorner)
    SwipeablePackage(
        shipment = shipment,
        state = packages,
        onOpen = onOpen,
        shape = shape,
        modifier = Modifier.padding(horizontal = PracelySpacing.md),
    ) { actions, onClick, onHold ->
        Board(
            actions
                .clip(shape)
                .combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = "More actions",
                    onLongClick = onHold,
                    onClick = onClick,
                )
                .then(
                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier,
                )
                .semantics(mergeDescendants = true) { this.selected = selected },
        ) {
            LeadText(
                shipment,
                group,
                packages.courierName(shipment.courierId),
                packages.isWebsiteOnly(shipment.courierId),
            )
        }
    }
}

@Composable
private fun LeadText(shipment: Shipment, group: ArrivalGroup?, courierName: String, websiteOnly: Boolean) {
    val board = PracelyThemeTokens.board
    val words = remember(shipment) { packageHeadline(shipment, courierName, websiteOnly) }
    val overline = group?.takeIf { it != ArrivalGroup.LATER }?.title?.takeIf { it != words.headline }
    Column {
        if (overline != null) {
            Text(
                overline,
                style = MaterialTheme.typography.titleMedium,
                color = packageStatusColor(shipment, plain = board.quiet),
            )
        }
        BoardHeadlineText(words.headline, words.detail)
    }
    val statusIsElsewhere = websiteOnly && shipment.status == CanonicalStatus.UNKNOWN
    if (shipment.status.showsRoute && !statusIsElsewhere) {
        RouteLine(
            reached = DeliveryStep.reached(shipment.status),
            color = packageStatusColor(shipment, plain = board.ink),
            ahead = board.line,
            background = board.surface,
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    packageRowTitle(shipment, courierName),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (shipment.isFavorite) FavoriteMark(tint = board.quiet)
            }
            Text(
                packageBoardLine(shipment, words.headline, courierName, websiteOnly),
                style = MaterialTheme.typography.bodyMedium,
                color = board.quiet,
            )
            failedRefreshLine(shipment)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = board.quiet)
            }
        }
        CourierLogo(
            courierId = shipment.courierId,
            size = 40.dp,
            modifier = Modifier.padding(start = PracelySpacing.sm),
        )
    }
}

@Composable
private fun NothingOnTheWay(board: HomeBoard, packages: PackageListState) {
    Board(Modifier.padding(horizontal = PracelySpacing.md)) {
        BoardHeadlineText(
            headline = "Nothing on the way",
            detail = board.justArrived.firstOrNull()?.let { "Last to arrive: ${packages.nameOf(it)}" },
        )
    }
}

@Composable
private fun FirstPackage() {
    Column {
        Board(Modifier.padding(horizontal = PracelySpacing.md)) {
            BoardHeadlineText("Know when it arrives", detail = "Every courier, in one place.")
        }
        Column(
            Modifier.padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(PracelySpacing.lg),
        ) {
            FirstPackageLine(
                Icons.Outlined.ContentPaste,
                "Copy a tracking number",
                "Come back here and Pracely offers to track it.",
            )
            FirstPackageLine(
                Icons.Outlined.Share,
                "Or share a delivery message",
                "In your messages app, choose Share, then Pracely.",
            )
            FirstPackageLine(
                Icons.Outlined.Lock,
                "It stays on this phone",
                "No account. Only the tracking number is sent, to its courier.",
            )
        }
    }
}

@Composable
private fun FirstPackageLine(icon: ImageVector, title: String, text: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MoreRows(board: HomeBoard, navigation: HomeNavigation) {
    Column(Modifier.padding(horizontal = PracelySpacing.screen).padding(top = PracelySpacing.lg)) {
        Rule()
        ActionRow(
            "All packages",
            navigation.onAllPackages,
            supporting = "${board.total} in total, with search",
            opensMore = true,
        )
        if (board.hasDelivered) {
            Rule()
            ActionRow(
                "Delivery times",
                navigation.onDeliveryTimes,
                supporting = "How long each courier takes",
                opensMore = true,
            )
        }
    }
}
