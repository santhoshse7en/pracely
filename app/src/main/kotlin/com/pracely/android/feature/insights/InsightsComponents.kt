package com.pracely.android.feature.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.core.ui.theme.isLargeText
import com.pracely.domain.insights.CourierInsight
import com.pracely.domain.insights.DeliveryInsights
import com.pracely.domain.insights.DeliveryInsightsBuilder
import com.pracely.domain.insights.RICH_INSIGHTS_MIN_DELIVERED
import com.pracely.domain.insights.TYPICAL_DELIVERY_MIN_SAMPLES
import com.pracely.domain.model.CourierId
import kotlinx.coroutines.delay

@Composable
fun InsightsHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Calculated locally.\nYour insights stay on your phone.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun EstimatesUnlockedBanner(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut(),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "🎉", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Delivery estimates unlocked",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
fun InsightsUnlockHint(deliveredCount: Int, hasRichInsights: Boolean) {
    if (hasRichInsights || deliveredCount == 0) return
    val remaining = (RICH_INSIGHTS_MIN_DELIVERED - deliveredCount).coerceAtLeast(1)
    Text(
        text = if (deliveredCount < TYPICAL_DELIVERY_MIN_SAMPLES) {
            val left = (TYPICAL_DELIVERY_MIN_SAMPLES - deliveredCount).coerceAtLeast(1)
            "$left more ${if (left == 1) "delivery" else "deliveries"} to unlock estimates"
        } else {
            "$remaining more delivered ${if (remaining == 1) "package" else "packages"} " +
                "until richer insights unlock"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun InsightsStatRow(data: DeliveryInsights) {
    val tiles: @Composable (Modifier) -> Unit = { tileModifier ->
        InsightStatTile(
            icon = Icons.Outlined.LocalShipping,
            label = "Active",
            value = data.activeCount.toString(),
            modifier = tileModifier,
        )
        InsightStatTile(
            icon = Icons.Outlined.CheckCircle,
            label = "Delivered",
            value = data.deliveredCount.toString(),
            modifier = tileModifier,
        )
        InsightStatTile(
            icon = Icons.Outlined.FolderOpen,
            label = "Archived",
            value = data.archivedCount.toString(),
            modifier = tileModifier,
        )
    }
    // Three across splits "Delivered" mid-word at large text sizes.
    if (isLargeText()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles(Modifier.weight(1f))
        }
    }
}

@Composable
fun TypicalDeliveryCard(deliveredCount: Int, medianHours: Double?, averageHours: Double?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🕒 Average delivery time",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(12.dp))
            when {
                medianHours != null -> {
                    Text(
                        text = DeliveryInsightsBuilder.formatHours(medianHours),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (averageHours != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Median · avg ${DeliveryInsightsBuilder.formatHours(averageHours)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                averageHours != null && deliveredCount >= TYPICAL_DELIVERY_MIN_SAMPLES -> {
                    Text(
                        text = DeliveryInsightsBuilder.formatHours(averageHours),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                else -> {
                    Text(
                        text = "Not enough data yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val remaining = (TYPICAL_DELIVERY_MIN_SAMPLES - deliveredCount).coerceAtLeast(0)
                    Text(
                        text = if (remaining > 0) {
                            "$deliveredCount of $TYPICAL_DELIVERY_MIN_SAMPLES deliveries\n" +
                                "$remaining more to unlock estimates"
                        } else {
                            "$deliveredCount of $TYPICAL_DELIVERY_MIN_SAMPLES deliveries"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    UnlockSegmentTrack(
                        filled = deliveredCount,
                        total = TYPICAL_DELIVERY_MIN_SAMPLES,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockSegmentTrack(filled: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (index < filled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        },
                    ),
            )
        }
    }
}

/** Shown as soon as a favorite emerges — not gated behind rich unlock. */
@Composable
fun FavoriteCourierCard(
    name: String,
    shipmentCount: Int,
    averageHours: Double?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🏆 Favorite courier",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(if (shipmentCount == 1) "1 delivery" else "$shipmentCount deliveries")
                    averageHours?.let {
                        append(" · Average ")
                        append(DeliveryInsightsBuilder.formatHours(it))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun RichInsightsGrid(data: DeliveryInsights) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightStatTile(
                icon = Icons.Outlined.Inventory2,
                label = "Total tracked",
                value = data.totalShipments.toString(),
                modifier = Modifier.weight(1f),
            )
            InsightStatTile(
                icon = Icons.Outlined.Schedule,
                label = "Avg delivery",
                value = data.averageDeliveryHours?.let(DeliveryInsightsBuilder::formatHours) ?: "—",
                modifier = Modifier.weight(1f),
                valueStyle = MaterialTheme.typography.titleSmall,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightStatTile(
                icon = PracelyIcons.Hub,
                label = "Cities visited",
                value = data.citiesVisited.toString(),
                modifier = Modifier.weight(1f),
            )
            InsightStatTile(
                icon = PracelyIcons.Airport,
                label = "Airports",
                value = data.airportsVisited.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightStatTile(
                icon = PracelyIcons.Hub,
                label = "Hubs",
                value = data.hubsVisited.toString(),
                modifier = Modifier.weight(1f),
            )
            InsightStatTile(
                icon = Icons.Outlined.Star,
                label = "Favorite",
                value = data.favoriteCourierName ?: "—",
                modifier = Modifier.weight(1f),
                valueStyle = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
fun DeliverySpeedRow(fastestHours: Double?, slowestHours: Double?) {
    if (fastestHours == null && slowestHours == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        fastestHours?.let { hours ->
            InsightStatTile(
                icon = Icons.Outlined.LocalShipping,
                label = "⚡ Fastest",
                value = DeliveryInsightsBuilder.formatHours(hours),
                modifier = Modifier.weight(1f),
                valueStyle = MaterialTheme.typography.titleSmall,
            )
        }
        slowestHours?.let { hours ->
            InsightStatTile(
                icon = Icons.Outlined.Schedule,
                label = "🐢 Slowest",
                value = DeliveryInsightsBuilder.formatHours(hours),
                modifier = Modifier.weight(1f),
                valueStyle = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
fun DeliveryRouteCard(labels: List<String>) {
    if (labels.size < 2) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Your deliveries",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(12.dp))
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (index == labels.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (index < labels.lastIndex) {
                    Text(
                        text = "↓",
                        modifier = Modifier.padding(vertical = 2.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun YourCouriersSection(
    couriers: List<CourierInsight>,
    favoriteCourierId: CourierId?,
) {
    if (couriers.isEmpty()) return
    Text(
        text = "🚚 Most used couriers",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics { heading() },
    )
    Spacer(modifier = Modifier.height(8.dp))
    val totalShipments = couriers.sumOf { it.shipmentCount }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        couriers.forEach { courier ->
            CourierInsightCard(
                courier = courier,
                isFavorite = courier.courierId == favoriteCourierId,
                activityShare = courier.shipmentCount / totalShipments.toFloat(),
            )
        }
    }
}

@Composable
fun CourierInsightCard(
    courier: CourierInsight,
    isFavorite: Boolean,
    activityShare: Float,
) {
    val sharePercent = (activityShare * 100f).roundSharePercent()
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CourierLogo(courierId = courier.courierId, size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = courier.courierDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isFavorite) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = "Most used",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = shipmentCountLabel(courier.shipmentCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    courier.lastUsedEpochMillis?.let { millis ->
                        Text(
                            text = formatLastUsed(millis),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = courierStatusLine(courier),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "$sharePercent%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                if (activityShare > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(activityShare.coerceIn(0.04f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
fun InsightsPrivacyFooter() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "🔒 Privacy · 100%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Everything stored locally.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrivacyBadge(Icons.Outlined.Analytics, "No analytics")
                PrivacyBadge(Icons.Outlined.CloudOff, "No cloud")
                PrivacyBadge(Icons.Outlined.NoAccounts, "No account")
            }
        }
    }
}

@Composable
private fun PrivacyBadge(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun InsightStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier,
    valueStyle: androidx.compose.ui.text.TextStyle =
        MaterialTheme.typography.headlineMedium.copy(fontSize = 40.sp),
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InsightsEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "📊", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Private insights will appear here",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Track a few packages to unlock delivery trends.\n\nYour insights stay on your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** One-shot celebration when estimates first unlock this session. */
@Composable
fun rememberEstimatesUnlockPulse(deliveredCount: Int, medianHours: Double?): Boolean {
    var showBanner by remember { mutableStateOf(false) }
    var alreadyCelebrated by remember { mutableStateOf(false) }
    LaunchedEffect(deliveredCount, medianHours) {
        val unlocked = medianHours != null && deliveredCount >= TYPICAL_DELIVERY_MIN_SAMPLES
        if (unlocked && !alreadyCelebrated) {
            alreadyCelebrated = true
            showBanner = true
            delay(4_000)
            showBanner = false
        }
    }
    return showBanner
}

private fun Float.roundSharePercent(): Int =
    (this * 100f).toInt().coerceIn(0, 100)

private fun shipmentCountLabel(count: Int): String =
    if (count == 1) "1 shipment" else "$count shipments"

private fun courierStatusLine(courier: CourierInsight): String {
    val averageHours = courier.averageDeliveryHours
    return when {
        courier.deliveredCount == 0 && courier.inProgressCount > 0 -> "Waiting for delivery"
        courier.deliveredCount == 0 -> "Not enough data yet"
        averageHours != null ->
            "Avg ${DeliveryInsightsBuilder.formatHours(averageHours)} · ${courier.deliveredCount} delivered"
        else -> "${courier.deliveredCount} delivered"
    }
}

private fun formatLastUsed(epochMillis: Long): String {
    val days = ((System.currentTimeMillis() - epochMillis) / 86_400_000L).coerceAtLeast(0)
    return when (days) {
        0L -> "Last used today"
        1L -> "Last used yesterday"
        in 2..6 -> "Last used $days days ago"
        else -> "Last used ${days / 7} weeks ago"
    }
}
