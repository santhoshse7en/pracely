package com.pracely.domain.copy

import com.pracely.domain.journey.FacilityCatalog
import com.pracely.domain.model.CanonicalStatus

/**
 * Turns courier jargon into calm, human explanations —
 * AI-quality clarity without saying "AI".
 *
 * Further Connected → On the way to the next sorting center
 * Redirected → Courier created a new tracking number…
 * Wrong Pincode → Address issue detected…
 */
data class ScanStory(
    val title: String,
    val subtitle: String?,
    /** Original courier wording when we rewrote it — shown on expand. */
    val originalMessage: String? = null,
)

object ScanStoryTranslator {

    @Suppress("CyclomaticComplexMethod", "LongMethod") // Status → copy table; complexity is nominal.
    fun translate(
        status: CanonicalStatus,
        description: String,
        location: String?,
        nextLocation: String? = null,
    ): ScanStory {
        val place = location?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { FacilityCatalog.displayLabel(it) }
        val next = nextLocation?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { FacilityCatalog.displayLabel(it) }
            ?.takeIf { it != place }
        val lower = description.lowercase()
        val raw = description.trim().takeIf { it.isNotEmpty() }

        smartExplanation(lower, place, next)?.let { return it.rememberOriginal(raw) }

        return when (status) {
            CanonicalStatus.PICKED_UP -> ScanStory(
                title = if (place != null) "Picked up in $place" else "Picked up",
                subtitle = null,
            )
            CanonicalStatus.AT_HUB -> ScanStory(
                title = if (place != null) "Reached $place" else "At the hub",
                subtitle = next?.let { "Next stop $it" },
            )
            CanonicalStatus.IN_TRANSIT -> ScanStory(
                title = "On the way to the next sorting center",
                subtitle = when {
                    place != null && next != null -> "Leaving $place · toward $next"
                    place != null -> "Leaving $place"
                    next != null -> "Heading toward $next"
                    else -> null
                },
            )
            CanonicalStatus.OUT_FOR_DELIVERY -> ScanStory(
                title = "Out for delivery",
                subtitle = place?.let { "Near $it" } ?: "Almost home",
            )
            CanonicalStatus.DELIVERED -> ScanStory(
                title = if (place != null) "Delivered in $place" else "Delivered",
                subtitle = null,
            )
            CanonicalStatus.REROUTED -> ScanStory(
                title = "Courier created a new tracking number",
                subtitle = "We'll continue following it automatically.",
            )
            CanonicalStatus.ATTEMPT_MISSED -> ScanStory(
                title = "Missed you",
                subtitle = "Will try again",
            )
            CanonicalStatus.RESCHEDULED -> ScanStory(
                title = "Delivery postponed",
                subtitle = place?.let { "Back at $it" },
            )
            CanonicalStatus.RETURN_IN_PROGRESS -> ScanStory(
                title = "Return initiated",
                subtitle = place?.let { "Leaving $it" } ?: "On the way to sender",
            )
            CanonicalStatus.RETURNED -> ScanStory(
                title = "Returned to sender",
                subtitle = place?.let { "Via $it" },
            )
            CanonicalStatus.DELAYED -> ScanStory(
                title = "Running a little late",
                subtitle = place?.let { "Last seen in $place" },
            )
            CanonicalStatus.EXCEPTION, CanonicalStatus.FAILED -> ScanStory(
                title = "Needs a little attention",
                subtitle = place?.let { "Last seen in $place" },
            )
            else -> ScanStory(
                title = place ?: softenRaw(description),
                subtitle = if (place != null) softenRaw(description).takeIf { it != place } else null,
            )
        }.rememberOriginal(raw)
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod") // Ordered keyword table; first match wins.
    private fun smartExplanation(lower: String, place: String?, next: String?): ScanStory? = when {
        "prohibited area" in lower || "entry restricted" in lower -> ScanStory(
            title = "Couldn't deliver",
            subtitle = "The courier wasn't allowed into the area.",
        )
        ("shifted" in lower && "address" in lower) ||
            "address changed" in lower ||
            "address change" in lower ||
            ("c'nee" in lower && "shift" in lower) ||
            ("consignee" in lower && "shift" in lower) -> ScanStory(
            title = "Address changed",
            subtitle = "Courier updated the delivery address.",
        )
        "wrong pincode" in lower ||
            "incorrect address" in lower ||
            "address incomplete" in lower ||
            ("address" in lower && "impact" in lower) -> ScanStory(
            title = "Address issue detected",
            subtitle = "Delivery may be delayed.",
        )
        "redirected" in lower ||
            "new airway" in lower ||
            "new awb" in lower ||
            "rerout" in lower -> ScanStory(
            title = "Courier created a new tracking number",
            subtitle = "We'll continue following it automatically.",
        )
        "further connected" in lower ||
            ("connected" in lower && "further" in lower) ||
            "dispatched" in lower ||
            "forwarded" in lower -> ScanStory(
            title = "On the way to the next sorting center",
            subtitle = when {
                place != null && next != null -> "Leaving $place · toward $next"
                place != null -> "Leaving $place"
                next != null -> "Heading toward $next"
                else -> null
            },
        )
        "out for delivery" in lower -> ScanStory(
            title = "Out for delivery",
            subtitle = place?.let { "Near $it" } ?: "Almost home",
        )
        "returned" in lower ||
            "dto" in lower ||
            "delivered to seller" in lower ||
            "delivered_seller" in lower -> ScanStory(
            title = "Returned to sender",
            subtitle = place?.let { "Via $it" },
        )
        "delivered" in lower -> ScanStory(
            title = if (place != null) "Delivered in $place" else "Delivered",
            subtitle = null,
        )
        "arrived" in lower || "received" in lower -> ScanStory(
            title = if (place != null) "Reached $place" else "Checked in",
            subtitle = next?.let { "Next stop $it" },
        )
        "picked up" in lower || "pickup" in lower -> ScanStory(
            title = if (place != null) "Picked up in $place" else "Picked up",
            subtitle = null,
        )
        "consignee not available" in lower ||
            ("attempt" in lower && "delivery" in lower) -> ScanStory(
            title = "Delivery attempted",
            subtitle = "Customer unavailable",
        )
        "rto" in lower ||
            "return to origin" in lower ||
            ("return" in lower && "initiat" in lower) -> ScanStory(
            title = "Return initiated",
            subtitle = place?.let { "Via $it" } ?: "On the way to sender",
        )
        else -> null
    }

    private fun ScanStory.rememberOriginal(raw: String?): ScanStory {
        if (raw == null) return this
        val soft = softenRaw(raw)
        if (title.equals(soft, ignoreCase = true) || title.equals(raw, ignoreCase = true)) {
            return this
        }
        return copy(originalMessage = raw)
    }

    private fun softenRaw(description: String): String =
        description.trim()
            .removePrefix("Shipment ")
            .removePrefix("shipment ")
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Update" }
}
