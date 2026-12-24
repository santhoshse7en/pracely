package com.pracely.courier.fake

import com.pracely.courier.api.BaseCourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.courier.DetectionResult
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.result.Outcome

/**
 * Deterministic fake for unit tests.
 */
class FakeCourierProvider : BaseCourierProvider() {
    override val id: CourierId = CourierId("fake")
    override val displayName: String = "Fake Courier"
    override val access: CourierAccess = CourierAccess.DIRECT
    override val capabilities: Set<CourierCapability> =
        setOf(CourierCapability.TRACK, CourierCapability.DETECT)

    override fun detect(trackingNumber: TrackingNumber): DetectionResult =
        if (trackingNumber.value.startsWith("FAKE", ignoreCase = true)) {
            DetectionResult(id, DetectionConfidence.HIGH)
        } else {
            DetectionResult(id, DetectionConfidence.NONE)
        }

    override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> {
        val now = System.currentTimeMillis()
        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = id,
                status = CanonicalStatus.IN_TRANSIT,
                events = listOf(
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = now,
                        status = CanonicalStatus.CREATED,
                        rawStatus = "Created",
                        description = "Shipment information received",
                        location = null,
                        fingerprint = "fake-info-$now",
                    ),
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = now,
                        status = CanonicalStatus.IN_TRANSIT,
                        rawStatus = "In Transit",
                        description = "Package is in transit",
                        location = "Bengaluru",
                        fingerprint = "fake-transit-$now",
                    ),
                ),
                etaEpochMillis = null,
                contentFingerprint = "fake-${trackingNumber.value}",
                fetchedAtEpochMillis = now,
            ),
        )
    }
}
