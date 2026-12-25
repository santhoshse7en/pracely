package com.pracely.domain.model

import com.pracely.domain.intelligence.PackageIntelligence
import com.pracely.domain.merchant.MerchantId

/**
 * Domain shipment aggregate (UI and repositories speak this language).
 */
data class Shipment(
    val id: ShipmentId,
    val trackingNumber: TrackingNumber,
    val courierId: CourierId,
    val title: String?,
    /** Where it was bought (Nykaa, AJIO…); null when unknown. */
    val merchantId: MerchantId? = null,
    /** Merchant order number from SMS/receipts; display-only, never used for tracking. */
    val orderId: String? = null,
    /**
     * Replacement AWB issued by the courier (redirect / rebook). When set, the
     * detail screen treats this shipment as historical and auto-adopts the
     * successor onto the same card (clearing this field and moving
     * [trackingNumber] forward).
     */
    val successorTrackingNumber: TrackingNumber? = null,
    /** Previous AWB after a successful transfer — kept for timeline context. */
    val previousTrackingNumber: TrackingNumber? = null,
    val status: CanonicalStatus,
    val etaEpochMillis: Long?,
    val isFavorite: Boolean,
    val notes: String?,
    val lastRefreshedAtEpochMillis: Long?,
    val lastAttemptAtEpochMillis: Long?,
    val lastErrorCode: String?,
    val lastErrorMessage: String?,
    val contentFingerprint: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val deliveredAtEpochMillis: Long?,
    val notificationEnabled: Boolean,
    val manualDelivered: Boolean,
    /** When set, the shipment is hidden from Active/Completed and lives in Archive. */
    val archivedAtEpochMillis: Long? = null,
    /** Clean hub/city from the latest scan — powers "Moving through Chennai". */
    val lastKnownLocation: String? = null,
)

/**
 * The thing people remember — product name first, never the AWB.
 * Infers "Credit Card" / "Amazon Order" / "Blue Dart Shipment" when the title
 * is blank, a generic placeholder, or courier facility jargon. The user's own note
 * is left out: "call my phone first" must not turn the package into a phone.
 */
fun Shipment.packageDisplayTitle(courierDisplayName: String? = null): String =
    PackageIntelligence.displayTitle(
        title = title,
        merchantId = merchantId,
        location = lastKnownLocation,
        orderId = orderId,
        courierDisplayName = courierDisplayName,
    )

/** Glyph that matches what the package *is* — magical, never manual. */
fun Shipment.packageEmoji(): String =
    PackageIntelligence.emoji(title, merchantId, location = lastKnownLocation, orderId = orderId)

/** Product kind for avatar icons (shoes / laptop / phone / …). */
fun Shipment.packageKind() =
    PackageIntelligence.kind(title, merchantId, location = lastKnownLocation, orderId = orderId)

data class TrackingEvent(
    val id: String,
    val shipmentId: ShipmentId,
    val eventTimeEpochMillis: Long?,
    val receivedAtEpochMillis: Long,
    val status: CanonicalStatus,
    val rawStatus: String?,
    val description: String,
    val location: String?,
    val sortKey: Long,
    val fingerprint: String,
)

data class ShipmentDetail(
    val shipment: Shipment,
    val events: List<TrackingEvent>,
)

/** The user said "delivered" and no courier scan has confirmed it since. */
fun ShipmentDetail.canUnmarkDelivered(): Boolean =
    shipment.manualDelivered && events.none { it.status == CanonicalStatus.DELIVERED }

data class ShipmentError(
    val code: String,
    val message: String,
)
