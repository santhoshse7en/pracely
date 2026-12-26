package com.pracely.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.model.CanonicalStatus

/** The one color for each canonical status. Always shown next to words, never alone. */
@Suppress("CyclomaticComplexMethod") // Exhaustive enum → color table; complexity is nominal.
@Composable
fun shipmentStatusColor(status: CanonicalStatus, isArchived: Boolean = false): Color {
    val colors = PracelyThemeTokens.status
    if (isArchived) return colors.archived
    return when (status) {
        CanonicalStatus.UNKNOWN, CanonicalStatus.CANCELLED -> colors.unknown
        CanonicalStatus.CREATED -> colors.created
        CanonicalStatus.PICKED_UP,
        CanonicalStatus.IN_TRANSIT,
        CanonicalStatus.AT_HUB,
        CanonicalStatus.REROUTED,
        -> colors.transit
        CanonicalStatus.OUT_FOR_DELIVERY -> colors.outForDelivery
        CanonicalStatus.DELIVERED -> colors.delivered
        CanonicalStatus.FAILED, CanonicalStatus.ATTEMPT_MISSED, CanonicalStatus.LOST -> colors.failed
        CanonicalStatus.DELAYED, CanonicalStatus.RESCHEDULED -> colors.delayed
        CanonicalStatus.EXCEPTION -> colors.exception
        CanonicalStatus.RETURN_IN_PROGRESS, CanonicalStatus.RETURNED -> colors.returned
    }
}
