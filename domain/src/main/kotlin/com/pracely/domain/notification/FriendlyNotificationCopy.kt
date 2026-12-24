package com.pracely.domain.notification

import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.CanonicalStatus

/**
 * Human notifications — milestone clarity over frequency.
 *
 * 👟 Running shoes is out for delivery.
 * Usually arrives in the next few hours.
 *
 * 🪪 Your passport reached Chennai Airport.
 * Usually one stop before local delivery.
 */
object FriendlyNotificationCopy {

    @Suppress("CyclomaticComplexMethod") // Status → copy table; complexity is nominal.
    fun title(
        status: CanonicalStatus,
        packageEmoji: String,
        packageLabel: String,
        locationLabel: String?,
    ): String {
        val emoji = packageEmoji.ifBlank { statusEmoji(status) }
        val name = packageLabel.trim().ifBlank { "Your delivery" }
        val place = locationLabel?.takeIf { it.isNotBlank() }
        return when (status) {
            CanonicalStatus.OUT_FOR_DELIVERY ->
                "$emoji $name is out for delivery."
            CanonicalStatus.DELIVERED ->
                if (place != null && place != "Destination" && place != "Home") {
                    "$emoji $name was delivered in $place."
                } else {
                    "$emoji $name was delivered."
                }
            CanonicalStatus.ATTEMPT_MISSED ->
                "$emoji Missed you — $name will try again."
            CanonicalStatus.RESCHEDULED ->
                "$emoji Delivery of $name was postponed."
            CanonicalStatus.REROUTED ->
                "$emoji $name got a new tracking number."
            CanonicalStatus.RETURN_IN_PROGRESS ->
                "$emoji $name is heading back to the sender."
            CanonicalStatus.RETURNED ->
                "$emoji $name was returned to the sender."
            CanonicalStatus.DELAYED ->
                "$emoji $name is running a little late."
            CanonicalStatus.PICKED_UP ->
                if (place != null) {
                    "$emoji $name was picked up in $place."
                } else {
                    "$emoji $name was picked up."
                }
            CanonicalStatus.CREATED ->
                "$emoji $name is awaiting pickup."
            CanonicalStatus.AT_HUB, CanonicalStatus.IN_TRANSIT ->
                if (place != null) {
                    "$emoji $name reached $place."
                } else {
                    "$emoji $name is on the move."
                }
            CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION ->
                "$emoji $name needs a little attention."
            CanonicalStatus.CANCELLED ->
                "$emoji $name was cancelled."
            CanonicalStatus.LOST ->
                "$emoji $name was reported lost."
            CanonicalStatus.UNKNOWN ->
                "$emoji Update on $name."
        }
    }

    @Suppress("CyclomaticComplexMethod") // Status → copy table; complexity is nominal.
    fun body(
        status: CanonicalStatus,
        locationLabel: String?,
    ): String {
        val place = locationLabel?.takeIf { it.isNotBlank() }
        return when (status) {
            CanonicalStatus.OUT_FOR_DELIVERY ->
                "Usually arrives in the next few hours — keep your phone nearby."
            CanonicalStatus.DELIVERED -> "You're all set."
            CanonicalStatus.ATTEMPT_MISSED -> "Usually another attempt tomorrow."
            CanonicalStatus.RESCHEDULED -> "We'll ping you when it's out again."
            CanonicalStatus.REROUTED -> "We'll keep following the new number automatically."
            CanonicalStatus.RETURN_IN_PROGRESS -> "On its way back to the sender."
            CanonicalStatus.RETURNED -> "Back with the sender."
            CanonicalStatus.DELAYED -> "Still moving — timing slipped a little."
            CanonicalStatus.PICKED_UP -> "Journey just started."
            CanonicalStatus.CREATED -> "Waiting for the courier to collect it."
            CanonicalStatus.AT_HUB, CanonicalStatus.IN_TRANSIT -> when {
                place != null && place.contains("Airport", ignoreCase = true) ->
                    "Usually one stop before local delivery."
                place != null && place.contains("Hub", ignoreCase = true) ->
                    "Sorting before the next hop."
                else -> "Still travelling toward you."
            }
            CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION ->
                "Open Pracely for the latest details."
            CanonicalStatus.CANCELLED, CanonicalStatus.LOST ->
                "Open Pracely for the details."
            CanonicalStatus.UNKNOWN -> "Tap for the full journey."
        }
    }

    /** Prefer a clean hub name from the catalog when the raw scan is noisy. */
    fun locationLabel(rawLocation: String?): String? {
        val raw = rawLocation?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return FacilityCatalog.displayLabel(raw)
    }

    private fun statusEmoji(status: CanonicalStatus): String = when (status) {
        CanonicalStatus.OUT_FOR_DELIVERY -> "🚚"
        CanonicalStatus.DELIVERED -> "🏠"
        CanonicalStatus.RETURN_IN_PROGRESS, CanonicalStatus.RETURNED -> "↩"
        CanonicalStatus.FAILED, CanonicalStatus.EXCEPTION, CanonicalStatus.DELAYED -> "⚠"
        CanonicalStatus.IN_TRANSIT -> "✈"
        CanonicalStatus.AT_HUB -> "🏢"
        else -> "📦"
    }
}
