package com.pracely.android.feature.packages

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pracely.android.ui.format.failedRefreshLine
import com.pracely.android.ui.format.highlightQueryMatch
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.shipmentStatusColor
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.core.ui.theme.isLargeText
import com.pracely.core.ui.theme.withEvenFigures
import com.pracely.domain.arrivals.ArrivalBoardCopy
import com.pracely.domain.arrivals.ArrivalDate
import com.pracely.domain.arrivals.ArrivalGroup
import com.pracely.domain.arrivals.BoardHeadline
import com.pracely.domain.copy.HomeCardCopy
import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment

/** One package as a line on the board: who carries it, what, where, when. */
@Composable
fun PackageRow(
    shipment: Shipment,
    courierName: String,
    websiteOnly: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: String = "",
    selected: Boolean = false,
    /** Off where nothing above the row says which day it is. */
    underDay: Boolean = false,
) {
    val date = remember(shipment, underDay) { rowDate(shipment, underDay) }
    val clickable = modifier
        .fillMaxWidth()
        .combinedClickable(
            role = Role.Button,
            onLongClickLabel = "More actions",
            onLongClick = onLongClick,
            onClick = onClick,
        )
        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
        .semantics(mergeDescendants = true) { if (selected) this.selected = true }
        .padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.sm)
    val largeText = isLargeText()
    Row(clickable, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(PracelySpacing.leadingColumn)) {
            CourierLogo(courierId = shipment.courierId, size = 36.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PracelySpacing.xxs)) {
            // A narrow column can't hold a date at this size, so it goes above.
            if (date != null && largeText) {
                Text(
                    listOfNotNull(date.label, date.value).joinToString(" ").replaceFirstChar(Char::uppercase),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            PackageRowText(shipment, courierName, websiteOnly, highlight)
        }
        if (date != null && !largeText) DateText(date, Modifier.padding(start = PracelySpacing.sm))
    }
}

/** When it arrives, or when it arrived for finished packages. */
@Composable
private fun DateText(date: ArrivalDate, modifier: Modifier = Modifier) {
    val spoken = listOfNotNull(date.label, date.value).joinToString(" ")
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.End,
    ) {
        date.label?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium.inPhoneFont(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            date.value,
            style = when {
                date.value.length <= SHORT_VALUE -> MaterialTheme.typography.headlineSmall
                date.value.length <= MEDIUM_VALUE -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            }.withEvenFigures(),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PackageRowText(
    shipment: Shipment,
    courierName: String,
    websiteOnly: Boolean,
    highlight: String,
    modifier: Modifier = Modifier,
) {
    val matchColor = MaterialTheme.colorScheme.primary
    fun marked(text: String): AnnotatedString = highlightQueryMatch(text, highlight, matchColor)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                marked(packageRowTitle(shipment, courierName)),
                style = MaterialTheme.typography.titleMedium,
                maxLines = if (isLargeText()) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (shipment.isFavorite) FavoriteMark()
        }
        Text(
            packageStatusLine(shipment, courierName, websiteOnly),
            style = MaterialTheme.typography.bodyMedium,
            color = packageStatusColor(shipment),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val note = failedRefreshLine(shipment)
            ?: "Archived".takeIf { shipment.archivedAtEpochMillis != null }
        Text(
            marked(listOfNotNull(courierName, note).joinToString(" · ")),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        // A number is only shown when it is what the search found.
        val number = shipment.trackingNumber.value
        if (highlight.isNotBlank() && number.contains(highlight.trim(), ignoreCase = true)) {
            Text(
                marked(number),
                style = MaterialTheme.typography.bodySmall.withEvenFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun FavoriteMark(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Icon(
        Icons.Filled.Star,
        contentDescription = "Favorite",
        tint = tint,
        modifier = modifier
            .padding(start = PracelySpacing.xxs)
            .size(16.dp),
    )
}

/** Shop and product together when both are known: "Nykaa · Lipstick". */
fun packageRowTitle(shipment: Shipment, courierName: String): String {
    val title = packageDisplayTitle(shipment, courierName)
    val shop = shipment.merchantId?.let(MerchantRegistry::find)?.displayName ?: return title
    return if (title.contains(shop, ignoreCase = true)) title else "$title · $shop"
}

/** Where to look, or what Pracely is waiting for, until the courier gives a status. Null once it has. */
internal fun beforeFirstStatus(shipment: Shipment, courierName: String, websiteOnly: Boolean): String? = when {
    shipment.status != CanonicalStatus.UNKNOWN || shipment.manualDelivered -> null
    !shipment.lastKnownLocation.isNullOrBlank() -> null
    websiteOnly -> "Track on $courierName's website"
    else -> "Waiting for $courierName's first update"
}

/** What is happening and where; for a late package, the date it missed unless [withMissedDate] is off. */
fun packageStatusLine(
    shipment: Shipment,
    courierName: String,
    websiteOnly: Boolean,
    withMissedDate: Boolean = true,
): String {
    val snapshot = HomeCardCopy.snapshot(shipment.status, shipment.lastKnownLocation)
    val overdue = HomeCardCopy.overdueLine(shipment.status, shipment.etaEpochMillis)
        .takeIf { withMissedDate && shipment.archivedAtEpochMillis == null && !shipment.manualDelivered }
    val status = when {
        shipment.manualDelivered -> "Delivered"
        else -> beforeFirstStatus(shipment, courierName, websiteOnly) ?: snapshot.statusLine
    }
    return listOfNotNull(status, overdue ?: snapshot.locationLine).joinToString(" · ")
}

/** Colour only where the status asks for a look; "on the way" is the normal case. */
@Composable
fun packageStatusColor(shipment: Shipment, plain: Color = MaterialTheme.colorScheme.onSurface): Color = when {
    shipment.archivedAtEpochMillis != null -> MaterialTheme.colorScheme.onSurfaceVariant
    shipment.manualDelivered -> shipmentStatusColor(CanonicalStatus.DELIVERED)
    shipment.status in quietStatuses -> plain
    else -> shipmentStatusColor(shipment.status)
}

private fun rowDate(shipment: Shipment, underDay: Boolean): ArrivalDate? {
    val finished = shipment.status.isTerminal || shipment.manualDelivered || shipment.archivedAtEpochMillis != null
    return if (finished) {
        shipment.deliveredAtEpochMillis?.let(ArrivalBoardCopy::pastDate)
    } else {
        ArrivalBoardCopy.date(shipment.status, shipment.etaEpochMillis, underDay = underDay)
    }
}

private const val SHORT_VALUE = 3
private const val MEDIUM_VALUE = 5

private val quietStatuses = setOf(
    CanonicalStatus.UNKNOWN,
    CanonicalStatus.CREATED,
    CanonicalStatus.PICKED_UP,
    CanonicalStatus.IN_TRANSIT,
    CanonicalStatus.AT_HUB,
    CanonicalStatus.REROUTED,
    CanonicalStatus.CANCELLED,
)

/** The board's words, which say where to look while there is neither a date nor a status. */
internal fun packageHeadline(
    shipment: Shipment,
    courierName: String,
    websiteOnly: Boolean,
    deliveredAtEpochMillis: Long? = null,
): BoardHeadline {
    val place = shipment.lastKnownLocation?.takeIf { it.isNotBlank() }?.let(FacilityCatalog::displayLabel)
    return beforeFirstStatus(shipment, courierName, websiteOnly)
        ?.takeIf { shipment.etaEpochMillis == null }
        ?.let { BoardHeadline(it, null) }
        ?: ArrivalBoardCopy.headline(
            shipment.status,
            shipment.etaEpochMillis,
            place,
            deliveredAtEpochMillis = deliveredAtEpochMillis,
        )
}

/** Where and with whom, under a headline or label that may already have said the status. */
internal fun packageBoardLine(
    shipment: Shipment,
    headline: String,
    courierName: String,
    websiteOnly: Boolean,
): String {
    val status = packageStatusLine(shipment, courierName, websiteOnly, withMissedDate = false)
        .removePrefix(headline)
        .removePrefix(ArrivalGroup.OUT_FOR_DELIVERY.title)
        .removePrefix(" · ")
        .takeIf { it.isNotBlank() }
    return listOfNotNull(status, courierName).joinToString(" · ")
}
