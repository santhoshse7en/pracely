package com.pracely.domain.copy

import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.CanonicalStatus

/**
 * Home-list card voice — event-first, scannable at a glance.
 */
data class HomeCardSnapshot(
    val statusLine: String,
    val locationLine: String?,
    val showReturningBadge: Boolean,
)

data class HomeEtaLine(
    val primary: String,
    val secondary: String?,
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
        CanonicalStatus.OUT_FOR_DELIVERY -> "Out with delivery partner"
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
        CanonicalStatus.UNKNOWN -> place?.let { "Near $it" } ?: "On the way"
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

    /** Compact ETA for cards — never "Arrives should have arrived". */
    fun etaLine(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): HomeEtaLine? {
        if (status.isTerminal) return null
        if (status == CanonicalStatus.RETURN_IN_PROGRESS || status == CanonicalStatus.RETURNED) {
            return null
        }
        val confidence = ArrivalConfidenceCopy.forShipment(status, etaEpochMillis, nowEpochMillis)
            ?: return null
        val headline = confidence.headline.removePrefix("Likely ").trim()
        val primary = when {
            headline.equals("Running late", ignoreCase = true) -> "Running late"
            headline.equals("Today", ignoreCase = true) -> "Arrives today"
            headline.equals("Tomorrow", ignoreCase = true) -> "Arrives tomorrow"
            else -> "Arrives ${headline.lowercase()}"
        }
        val secondary = confidence.detail?.let(::cardTimeDetail)
        return HomeEtaLine(primary = primary, secondary = secondary)
    }

    private fun cardTimeDetail(detail: String): String? = when {
        detail.contains("% confidence", ignoreCase = true) -> null
        detail.equals("Expected delivery delayed", ignoreCase = true) -> detail
        detail.startsWith("Timing still", ignoreCase = true) -> null
        detail.contains("Usually by ", ignoreCase = true) ->
            "Before ${detail.substringAfter("Usually by ", "").trim()}"
        detail.contains("Usually delivered by ", ignoreCase = true) ->
            "Before ${detail.substringAfter("Usually delivered by ", "").trim()}"
        else -> detail
    }
}
