package com.pracely.domain.model

/**
 * Normalized snapshot returned by a courier adapter before local upsert.
 */
data class TrackingSnapshot(
    val trackingNumber: TrackingNumber,
    val courierId: CourierId,
    val status: CanonicalStatus,
    val events: List<TrackingSnapshotEvent>,
    val etaEpochMillis: Long?,
    val contentFingerprint: String,
    val fetchedAtEpochMillis: Long,
    /**
     * When the courier rebooks this consignment onto a replacement AWB
     * (Blue Dart "Redirected On New Airway Bill"), the successor waybill.
     * The app keeps one shipment card: the old AWB's journey stays visible
     * until the user continues, then tracking moves onto this number.
     */
    val successorTrackingNumber: TrackingNumber? = null,
)

data class TrackingSnapshotEvent(
    val eventTimeEpochMillis: Long?,
    val status: CanonicalStatus,
    val rawStatus: String?,
    val description: String,
    val location: String?,
    val fingerprint: String,
)
