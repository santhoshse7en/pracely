package com.pracely.android.testing

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber

fun sampleShipment(
    id: String,
    title: String? = "Shoes",
    status: CanonicalStatus = CanonicalStatus.IN_TRANSIT,
    archivedAt: Long? = null,
) = Shipment(
    id = ShipmentId(id),
    trackingNumber = TrackingNumber("awb-$id"),
    courierId = CourierId.Delhivery,
    title = title,
    status = status,
    etaEpochMillis = null,
    isFavorite = false,
    notes = null,
    lastRefreshedAtEpochMillis = null,
    lastAttemptAtEpochMillis = null,
    lastErrorCode = null,
    lastErrorMessage = null,
    contentFingerprint = null,
    createdAtEpochMillis = 1L,
    updatedAtEpochMillis = 1L,
    deliveredAtEpochMillis = null,
    notificationEnabled = true,
    manualDelivered = false,
    archivedAtEpochMillis = archivedAt,
)

fun sampleEvent(
    shipmentId: String,
    status: CanonicalStatus = CanonicalStatus.IN_TRANSIT,
    description: String = "In transit",
    location: String? = null,
    at: Long? = 10L,
) = TrackingEvent(
    id = "e1",
    shipmentId = ShipmentId(shipmentId),
    eventTimeEpochMillis = at,
    receivedAtEpochMillis = 10L,
    status = status,
    rawStatus = null,
    description = description,
    location = location,
    sortKey = 0L,
    fingerprint = "fp",
)
