package com.pracely.domain.copy

/**
 * Privacy as a product feature — surfaced in context, not buried in Settings.
 *
 * Success copy stays calm and accurate: we contact couriers for live status,
 * then keep your shipment history on-device (no Pracely account / cloud archive).
 */
object PrivacyCopy {

    const val STORED_LOCALLY = "Stored only on this device"

    /** Detail footer differentiator — Android + privacy identity. */
    const val DETAIL_FOOTER_TRUST =
        "Only this phone knows your shipment history. No account. No cloud. No ads."
    const val LAST_REFRESHED = "✓ Last refreshed"
    const val PRIVATE_STORED = "Private · Stored only on this device"
}
