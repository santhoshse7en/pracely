package com.pracely.domain.copy

/**
 * Privacy as a product feature — surfaced in context, not buried in Settings.
 *
 * Success copy stays calm and accurate: we contact couriers for live status,
 * then keep your shipment history on-device (no Pracely account / cloud archive).
 */
object PrivacyCopy {

    val STAYS_ON_PHONE = PrivacyFact(
        title = "Stays on this phone",
        detail = "Your packages, timelines, names and notes. Android's cloud backup skips them too.",
    )

    val SENT_TO_COURIERS = PrivacyFact(
        title = "Sent to the courier",
        detail = "The tracking number, each time Pracely checks for an update. " +
            "Like any website, the courier also sees your IP address.",
    )

    val SENT_TO_MAP = PrivacyFact(
        title = "Sent to the map service",
        detail = "Only when you open a map: OpenFreeMap sees your IP address and which areas load, " +
            "which can hint at the route. It never gets the tracking number.",
    )

    val NEVER_COLLECTED = PrivacyFact(
        title = "Never collected",
        detail = "No account, analytics or ads.",
    )

    val YOUR_CONTROL = PrivacyFact(
        title = "Your control",
        detail = "Export or delete everything anytime.",
    )

    /** What stays and what leaves, in the order it is shown. Keep in step with PRIVACY.md. */
    val DATA_FLOWS = listOf(STAYS_ON_PHONE, SENT_TO_COURIERS, SENT_TO_MAP)

    /** Detail footer differentiator — Android + privacy identity. */
    const val DETAIL_FOOTER_TRUST =
        "Your shipment history stays on this phone. No account. No cloud. No ads."
    const val LAST_REFRESHED = "Last refreshed"
    const val PRIVATE_STORED = "Private · Stored only on this device"
}

data class PrivacyFact(val title: String, val detail: String)
