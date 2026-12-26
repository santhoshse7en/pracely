package com.pracely.domain.copy

import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.CanonicalStatus
import java.time.ZoneId

/**
 * Home-list card voice — event-first, scannable at a glance.
 */
data class HomeCardSnapshot(
    val statusLine: String,
    val locationLine: String?,
    val showReturningBadge: Boolean,
)

object HomeCardCopy {

    fun snapshot(status: CanonicalStatus, rawLocation: String?): HomeCardSnapshot {
        val place = rawLocation?.trim()?.takeIf { it.isNotEmpty() }?.let(FacilityCatalog::displayLabel)
        return HomeCardSnapshot(
            statusLine = statusLine(status, place),
            locationLine = place?.takeUnless { statusLineUsesPlace(status) },
            showReturningBadge = status == CanonicalStatus.RETURN_IN_PROGRESS,
        )
    }

    @Suppress("CyclomaticComplexMethod") // Exhaustive enum → copy table; complexity is nominal.
    fun statusLine(status: CanonicalStatus, place: String? = null): String = when (status) {
        CanonicalStatus.OUT_FOR_DELIVERY -> "Out for delivery"
        CanonicalStatus.RETURN_IN_PROGRESS -> "Returning to sender"
        CanonicalStatus.RETURNED -> "Returned to sender"
        CanonicalStatus.DELIVERED -> place?.let { "Delivered in $it" } ?: "Delivered"
        CanonicalStatus.ATTEMPT_MISSED -> "Delivery attempted"
        CanonicalStatus.DELAYED -> place?.let { "Delayed near $it" } ?: "Delayed"
        CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION -> "Needs attention"
        CanonicalStatus.REROUTED -> "Rerouted"
        CanonicalStatus.RESCHEDULED -> "Rescheduled"
        CanonicalStatus.AT_HUB -> place?.let { "Reached $it" } ?: "At a hub"
        CanonicalStatus.PICKED_UP -> place?.let { "Picked up in $it" } ?: "Picked up"
        CanonicalStatus.IN_TRANSIT -> place?.let { "Left $it" } ?: "On the way"
        CanonicalStatus.CREATED -> "Awaiting pickup"
        CanonicalStatus.CANCELLED -> "Cancelled"
        CanonicalStatus.LOST -> "Reported lost"
        CanonicalStatus.UNKNOWN -> place?.let { "Near $it" } ?: "Waiting for the first update"
    }

    private fun statusLineUsesPlace(status: CanonicalStatus): Boolean = when (status) {
        CanonicalStatus.AT_HUB,
        CanonicalStatus.PICKED_UP,
        CanonicalStatus.IN_TRANSIT,
        CanonicalStatus.DELIVERED,
        CanonicalStatus.DELAYED,
        CanonicalStatus.UNKNOWN,
        -> true
        else -> false
    }

    /** The courier's date once it has slipped; the card stays quiet until then. */
    fun overdueLine(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String? = ArrivalCopy.forShipment(status, etaEpochMillis, nowEpochMillis, zone)
        ?.takeIf { it.isOverdue }
        ?.sentence
}
