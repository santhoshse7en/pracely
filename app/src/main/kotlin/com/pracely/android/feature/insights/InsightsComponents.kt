package com.pracely.android.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.component.Board
import com.pracely.core.ui.component.BoardHeadlineText
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.core.ui.theme.withEvenFigures
import com.pracely.domain.insights.CourierInsight
import com.pracely.domain.insights.DeliveryInsights
import com.pracely.domain.insights.DeliveryInsightsBuilder
import com.pracely.domain.insights.TYPICAL_DELIVERY_MIN_SAMPLES

@Composable
internal fun DeliveryTimes(data: DeliveryInsights, bottom: Dp) {
    val timed = remember(data) { data.courierStats.filter { it.averageDeliveryHours != null } }
    val untimed = remember(data) { data.courierStats.filter { it.averageDeliveryHours == null } }
    val longest = timed.maxOfOrNull { it.averageDeliveryHours ?: 0.0 } ?: 0.0
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottom + PracelySpacing.lg),
    ) {
        item {
            ReadableColumn {
                Board(Modifier.padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.xs)) {
                    UsualTime(data)
                }
            }
        }
        if (timed.isNotEmpty()) {
            item { Heading("Average by courier") }
            items(timed, key = { it.courierId.value }) { CourierTime(it, longest) }
        }
        if (untimed.isNotEmpty()) {
            item { Heading("Not timed yet") }
            items(untimed, key = { it.courierId.value }) { CourierTime(it, longest) }
        }
        item {
            ReadableColumn {
                Text(
                    "Counted from when you add a package to when it is delivered. Worked out on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.lg),
                )
            }
        }
    }
}

@Composable
private fun UsualTime(data: DeliveryInsights) {
    val median = data.medianDeliveryHours
    val fastest = data.fastestDeliveryHours
    val slowest = data.slowestDeliveryHours
    if (median != null) {
        BoardHeadlineText(
            DeliveryInsightsBuilder.formatHours(median),
            if (fastest != null && slowest != null) {
                "is usual. The quickest took ${DeliveryInsightsBuilder.formatHours(fastest)}, " +
                    "the slowest ${DeliveryInsightsBuilder.formatHours(slowest)}."
            } else {
                "is how long a package usually takes to reach you"
            },
        )
    } else {
        val left = (TYPICAL_DELIVERY_MIN_SAMPLES - data.deliveredCount).coerceAtLeast(1)
        BoardHeadlineText(
            "Too early to say",
            "Your usual time shows after $left more ${if (left == 1) "delivery" else "deliveries"}.",
        )
    }
}

@Composable
private fun Heading(text: String) {
    ReadableColumn { SectionHeading(text, Modifier.padding(horizontal = PracelySpacing.screen)) }
}

/** One courier on the shared scale, so a shorter bar is a quicker courier. */
@Composable
private fun CourierTime(courier: CourierInsight, longestHours: Double) {
    val hours = courier.averageDeliveryHours
    ReadableColumn {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { }
                .padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(PracelySpacing.md),
        ) {
            CourierLogo(courier.courierId, size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PracelySpacing.xxs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        courier.courierDisplayName,
                        style = MaterialTheme.typography.titleMedium.inPhoneFont(),
                        modifier = Modifier.weight(1f),
                    )
                    if (hours != null) {
                        Text(
                            DeliveryInsightsBuilder.formatHours(hours),
                            style = MaterialTheme.typography.titleMedium.withEvenFigures(),
                        )
                    }
                }
                if (hours != null && longestHours > 0) TimeBar((hours / longestHours).toFloat())
                Text(
                    packageCounts(courier),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TimeBar(fraction: Float) {
    Box(
        Modifier
            .padding(vertical = PracelySpacing.xxs)
            .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
            .height(8.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
    )
}

private fun packageCounts(courier: CourierInsight): String = listOfNotNull(
    "${courier.deliveredCount} delivered".takeIf { courier.deliveredCount > 0 },
    "${courier.inProgressCount} on the way".takeIf { courier.inProgressCount > 0 },
).joinToString(", ").ifEmpty { "Nothing delivered yet" }
