package com.pracely.android.feature.shipmentdetail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pracely.android.feature.packages.packageBoardLine
import com.pracely.android.feature.packages.packageRowTitle
import com.pracely.android.feature.packages.packageStatusColor
import com.pracely.android.ui.format.formatShortRelativeAgo
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.ui.component.Board
import com.pracely.core.ui.component.BoardHeadlineText
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.RouteLine
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.arrivals.ArrivalBoard
import com.pracely.domain.arrivals.ArrivalBoardCopy
import com.pracely.domain.arrivals.ArrivalGroup
import com.pracely.domain.arrivals.DeliveryStep
import com.pracely.domain.arrivals.showsRoute
import com.pracely.domain.copy.ArrivalCopy
import com.pracely.domain.insights.DeliveryInsightsBuilder
import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.Shipment

/** When, how far, what, who. [typicalHours] fills in when the courier gives no date. */
@Composable
internal fun PackageBoard(facts: PackageFacts, typicalHours: Double?, modifier: Modifier = Modifier) {
    val shipment = facts.shipment
    val board = PracelyThemeTokens.board
    val place = shipment.lastKnownLocation?.takeIf { it.isNotBlank() }?.let(FacilityCatalog::displayLabel)
    val words = remember(shipment) {
        ArrivalBoardCopy.headline(
            shipment.status,
            shipment.etaEpochMillis,
            place,
            deliveredAtEpochMillis = shipment.deliveredAtEpochMillis,
        )
    }
    val overline = remember(shipment) {
        ArrivalBoard.groupOf(shipment.status, shipment.etaEpochMillis)
            .takeIf { it in groupsWorthNaming }?.title?.takeIf { it != words.headline }
    }
    Board(modifier) {
        Column {
            if (overline != null) {
                Text(
                    overline,
                    style = MaterialTheme.typography.titleMedium,
                    color = packageStatusColor(shipment, plain = board.quiet),
                )
            }
            BoardHeadlineText(words.headline, words.detail ?: noDateDetail(facts, typicalHours))
        }
        if (shipment.status.showsRoute) {
            RouteLine(
                reached = DeliveryStep.reached(shipment.status),
                color = packageStatusColor(shipment, plain = board.ink),
                ahead = board.line,
                background = board.surface,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    packageRowTitle(shipment, facts.courierName),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    if (facts.onlyOnWebsite) {
                        facts.courierName
                    } else {
                        packageBoardLine(shipment, words.headline, facts.courierName)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = board.quiet,
                )
            }
            CourierLogo(shipment.courierId, size = 40.dp, modifier = Modifier.padding(start = PracelySpacing.sm))
        }
    }
}

private val groupsWorthNaming = setOf(ArrivalGroup.OUT_FOR_DELIVERY, ArrivalGroup.NEEDS_ATTENTION)

/** What to say in the date's place: how long this courier usually takes you, once that is known. */
private fun noDateDetail(facts: PackageFacts, typicalHours: Double?): String? {
    val shipment = facts.shipment
    val missing = ArrivalCopy.isDateMissing(
        status = shipment.status,
        etaEpochMillis = shipment.etaEpochMillis,
        hasCourierUpdate = shipment.lastRefreshedAtEpochMillis != null,
    )
    return when {
        facts.onlyOnWebsite || !missing || shipment.manualDelivered -> null
        typicalHours != null ->
            "No date yet. ${facts.courierName} usually takes ${DeliveryInsightsBuilder.formatHours(typicalHours)}."
        else -> ArrivalCopy.NO_DATE
    }
}

/** How old this is, when it is checked again, and the button to check now. */
@Composable
internal fun FreshnessRow(
    shipment: Shipment,
    policy: RefreshPolicy,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = PracelySpacing.screen, end = PracelySpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val updated = formatShortRelativeAgo(shipment.lastRefreshedAtEpochMillis)?.let { "Updated $it" }
        val finished = shipment.status.isTerminal || shipment.manualDelivered
        Text(
            when {
                isRefreshing -> "Asking the courier…"
                else -> listOfNotNull(
                    updated ?: "Not updated yet",
                    nextRefreshHint(shipment.lastRefreshedAtEpochMillis, policy, finished),
                ).joinToString(" · ")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
            if (isRefreshing) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
            }
        }
    }
}

internal fun nextRefreshHint(
    lastRefreshedAt: Long?,
    policy: RefreshPolicy,
    finished: Boolean,
    now: Long = System.currentTimeMillis(),
): String? {
    val interval = policy.intervalMinutes
    if (finished || interval == null || lastRefreshedAt == null) return null
    val remaining = interval - (now - lastRefreshedAt).coerceAtLeast(0L) / 60_000L
    return if (remaining <= 0) "next check soon" else "next check in $remaining min"
}
