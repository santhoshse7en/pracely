package com.pracely.core.database.mapper

import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.database.entity.TrackingEventEntity
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber

fun ShipmentEntity.toDomain(): Shipment = Shipment(
    id = ShipmentId(id),
    trackingNumber = TrackingNumber(trackingNumber),
    courierId = CourierId(courierId),
    title = title,
    merchantId = merchantId?.let(::MerchantId),
    orderId = orderId,
    successorTrackingNumber = successorTrackingNumber?.let(TrackingNumber::of),
    previousTrackingNumber = previousTrackingNumber?.let(TrackingNumber::of),
    status = runCatching { CanonicalStatus.valueOf(canonicalStatus) }
        .getOrDefault(CanonicalStatus.UNKNOWN),
    etaEpochMillis = etaAt,
    isFavorite = isFavorite,
    notes = notes,
    lastRefreshedAtEpochMillis = lastRefreshedAt,
    lastAttemptAtEpochMillis = lastAttemptAt,
    lastErrorCode = lastErrorCode,
    lastErrorMessage = lastErrorMessage,
    contentFingerprint = contentFingerprint,
    createdAtEpochMillis = createdAt,
    updatedAtEpochMillis = updatedAt,
    deliveredAtEpochMillis = deliveredAt,
    notificationEnabled = notificationEnabled,
    manualDelivered = manualDelivered,
    archivedAtEpochMillis = archivedAt,
    lastKnownLocation = lastKnownLocation,
)

fun TrackingEventEntity.toDomain(): TrackingEvent = TrackingEvent(
    id = id,
    shipmentId = ShipmentId(shipmentId),
    eventTimeEpochMillis = eventTime,
    receivedAtEpochMillis = receivedAt,
    status = runCatching { CanonicalStatus.valueOf(canonicalStatus) }
        .getOrDefault(CanonicalStatus.UNKNOWN),
    rawStatus = rawStatus,
    description = description,
    location = location,
    sortKey = sortKey,
    fingerprint = fingerprint,
)

fun Shipment.toEntity(): ShipmentEntity = ShipmentEntity(
    id = id.value,
    trackingNumber = trackingNumber.value,
    courierId = courierId.value,
    title = title,
    merchantId = merchantId?.value,
    orderId = orderId,
    successorTrackingNumber = successorTrackingNumber?.value,
    previousTrackingNumber = previousTrackingNumber?.value,
    canonicalStatus = status.name,
    etaAt = etaEpochMillis,
    isFavorite = isFavorite,
    notes = notes,
    lastRefreshedAt = lastRefreshedAtEpochMillis,
    lastAttemptAt = lastAttemptAtEpochMillis,
    lastErrorCode = lastErrorCode,
    lastErrorMessage = lastErrorMessage,
    contentFingerprint = contentFingerprint,
    createdAt = createdAtEpochMillis,
    updatedAt = updatedAtEpochMillis,
    deliveredAt = deliveredAtEpochMillis,
    notificationEnabled = notificationEnabled,
    manualDelivered = manualDelivered,
    archivedAt = archivedAtEpochMillis,
    lastKnownLocation = lastKnownLocation,
)
