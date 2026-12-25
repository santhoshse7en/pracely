// Naming: this file hosts the status→visual table alongside the data class.
@file:Suppress("Filename", "MatchingDeclarationName")

package com.pracely.core.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.model.CanonicalStatus

/**
 * Single source of visual identity per canonical status: color, icon, and
 * journey progress. Users recognize color + shape faster than text.
 */
data class StatusVisual(
    val color: Color,
    val icon: ImageVector,
    /** 0f..1f along the delivery journey; null when a bar makes no sense (failures, returns). */
    val progress: Float?,
)

/**
 * Soft page wash driven by shipment health — glanceable without reading status text.
 * Waiting gray · Transit blue · Out for delivery orange · Delivered green · Returned red.
 */
data class StatusAtmosphere(
    val top: Color,
    val mid: Color,
)

@Suppress("CyclomaticComplexMethod")
@Composable
fun statusAtmosphere(status: CanonicalStatus): StatusAtmosphere {
    val colors = PracelyThemeTokens.status
    val surface = MaterialTheme.colorScheme.surface

    // Soft wash — ~25% quieter than before so status tint never dominates content.
    fun wash(accent: Color, strength: Float = 0.16f) = StatusAtmosphere(
        top = androidx.compose.ui.graphics.lerp(surface, accent, strength * 0.85f),
        mid = androidx.compose.ui.graphics.lerp(surface, accent, strength * 0.85f * 0.45f),
    )
    return when (status) {
        CanonicalStatus.UNKNOWN, CanonicalStatus.CREATED, CanonicalStatus.CANCELLED ->
            wash(colors.created, 0.13f)
        CanonicalStatus.PICKED_UP, CanonicalStatus.IN_TRANSIT, CanonicalStatus.AT_HUB,
        CanonicalStatus.DELAYED, CanonicalStatus.REROUTED, CanonicalStatus.RESCHEDULED,
        -> wash(colors.transit, 0.21f)
        CanonicalStatus.OUT_FOR_DELIVERY, CanonicalStatus.ATTEMPT_MISSED ->
            wash(colors.outForDelivery, 0.22f)
        CanonicalStatus.DELIVERED -> wash(colors.delivered, 0.21f)
        CanonicalStatus.RETURN_IN_PROGRESS, CanonicalStatus.RETURNED ->
            wash(colors.returned, 0.22f) // Purple = reverse journey
        CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION, CanonicalStatus.LOST ->
            wash(colors.failed, 0.18f)
    }
}

/** One-glance timeline icon — never empty circles. */
@Suppress("CyclomaticComplexMethod")
fun timelineIcon(
    status: CanonicalStatus,
    location: String?,
    description: String,
): ImageVector {
    val lower = "$description ${location.orEmpty()}".lowercase()
    return when {
        status == CanonicalStatus.RETURN_IN_PROGRESS ||
            status == CanonicalStatus.RETURNED ||
            "return" in lower -> PracelyIcons.Return
        status == CanonicalStatus.FAILED ||
            status == CanonicalStatus.EXCEPTION ||
            status == CanonicalStatus.LOST ||
            status == CanonicalStatus.DELAYED ||
            "exception" in lower ||
            "failed" in lower ||
            "missed" in lower ||
            "not available" in lower -> Icons.Outlined.WarningAmber
        status == CanonicalStatus.DELIVERED || "delivered" in lower -> PracelyIcons.Delivered
        status == CanonicalStatus.OUT_FOR_DELIVERY ||
            "out for delivery" in lower ||
            "ofd" in lower -> PracelyIcons.Truck
        "airport" in lower ||
            status == CanonicalStatus.IN_TRANSIT && ("flight" in lower || "air" in lower) ||
            "further connected" in lower ||
            "depart" in lower -> PracelyIcons.Airport
        status == CanonicalStatus.AT_HUB ||
            status == CanonicalStatus.RESCHEDULED ||
            ("hub" in lower && "sort" !in lower) ||
            "process" in lower ||
            ("arrived" in lower && "airport" !in lower) ||
            ("received" in lower && "warehouse" !in lower) -> PracelyIcons.Hub
        "sort" in lower || "warehouse" in lower -> PracelyIcons.Package
        "delivery center" in lower || "delivery hub" in lower -> PracelyIcons.Truck
        status == CanonicalStatus.IN_TRANSIT || status == CanonicalStatus.REROUTED -> PracelyIcons.Airport
        else -> PracelyIcons.Package
    }
}

@Suppress("CyclomaticComplexMethod") // Exhaustive enum → visual table; complexity is nominal.
@Composable
fun statusVisual(status: CanonicalStatus): StatusVisual {
    val colors = PracelyThemeTokens.status
    return when (status) {
        CanonicalStatus.UNKNOWN -> StatusVisual(colors.unknown, PracelyIcons.Package, null)
        CanonicalStatus.CREATED -> StatusVisual(colors.created, PracelyIcons.Package, 0.08f)
        CanonicalStatus.PICKED_UP -> StatusVisual(colors.transit, PracelyIcons.Package, 0.2f)
        CanonicalStatus.IN_TRANSIT -> StatusVisual(colors.transit, PracelyIcons.Airport, 0.5f)
        CanonicalStatus.AT_HUB -> StatusVisual(colors.transit, PracelyIcons.Hub, 0.35f)
        CanonicalStatus.OUT_FOR_DELIVERY -> StatusVisual(colors.outForDelivery, PracelyIcons.Truck, 0.8f)
        CanonicalStatus.DELIVERED -> StatusVisual(colors.delivered, PracelyIcons.Delivered, 1f)
        CanonicalStatus.FAILED -> StatusVisual(colors.failed, PracelyIcons.Package, null)
        CanonicalStatus.DELAYED -> StatusVisual(colors.delayed, PracelyIcons.Truck, null)
        CanonicalStatus.EXCEPTION -> StatusVisual(colors.exception, PracelyIcons.Package, null)
        CanonicalStatus.REROUTED -> StatusVisual(colors.transit, PracelyIcons.Truck, 0.5f)
        CanonicalStatus.ATTEMPT_MISSED -> StatusVisual(colors.failed, PracelyIcons.Truck, 0.8f)
        CanonicalStatus.RESCHEDULED -> StatusVisual(colors.delayed, PracelyIcons.Hub, 0.35f)
        CanonicalStatus.RETURN_IN_PROGRESS ->
            StatusVisual(colors.returned, PracelyIcons.Return, null)
        CanonicalStatus.RETURNED -> StatusVisual(colors.returned, PracelyIcons.Return, null)
        CanonicalStatus.LOST -> StatusVisual(colors.failed, PracelyIcons.Package, null)
        CanonicalStatus.CANCELLED -> StatusVisual(colors.unknown, PracelyIcons.Package, null)
    }
}

/** Semantic status color — gray when archived; never mixes palette. */
@Composable
fun shipmentStatusColor(status: CanonicalStatus, isArchived: Boolean = false): Color {
    if (isArchived) return PracelyThemeTokens.status.archived
    return statusVisual(status).color
}
