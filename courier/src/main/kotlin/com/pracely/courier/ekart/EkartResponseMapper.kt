package com.pracely.courier.ekart

import com.pracely.courier.api.CourierParsing
import com.pracely.courier.api.CourierParsing.array
import com.pracely.courier.api.CourierParsing.firstString
import com.pracely.courier.api.CourierParsing.jsonObjectOrNull
import com.pracely.courier.api.CourierParsing.obj
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.serialization.json.Json

/**
 * Pure JSON → [TrackingSnapshot] mapper for Ekart's `trackings/v2` replies.
 *
 * The reply is keyed by tracking number and lists scans oldest first, with times in
 * epoch milliseconds. A number Ekart doesn't know gets an empty object. Anything else
 * is a Parse failure, so a format change is never shown as a missing package.
 */
class EkartResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    // One early return per kind of unusable reply; fixtures in src/test/resources/ekart pin them.
    @Suppress("LongMethod", "ReturnCount")
    fun map(trackingNumber: TrackingNumber, body: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val trimmed = body.trim()
        if (trimmed.startsWith("<")) {
            return Outcome.Failure(DomainError.Parse("Ekart returned a web page instead of tracking data"))
        }
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Ekart"))

        if (root.isEmpty()) {
            return Outcome.Failure(DomainError.NotFound("Tracking ID not found on Ekart"))
        }
        val node = root.obj(trackingNumber.value)
        val scans = node?.array("shipmentTrackingDetails")
            ?: return Outcome.Failure(DomainError.Parse("Couldn't read the reply from Ekart"))
        if (scans.isEmpty()) {
            return Outcome.Failure(DomainError.NotFound("Ekart has no scans for this package yet"))
        }

        // Ekart's own order is kept: a scan can carry an earlier time than the one before it.
        val events = scans.mapNotNull { element ->
            val scan = element.jsonObjectOrNull() ?: return@mapNotNull null
            val text = scan.firstString("statusDetails") ?: return@mapNotNull null
            val location = scan.firstString("city")
            val date = scan.firstString("date")

            TrackingSnapshotEvent(
                eventTimeEpochMillis = CourierParsing.parseTime(date),
                status = EkartStatusMapper.map(text),
                rawStatus = text,
                description = text.trim(),
                location = location?.trim()?.ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(text, location, date),
            )
        }

        if (events.isEmpty()) {
            return Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Ekart"))
        }

        // Ekart sends no overall status, so the latest scan Pracely understands decides it.
        val status = events.lastOrNull { it.status != CanonicalStatus.UNKNOWN }?.status
            ?: CanonicalStatus.UNKNOWN
        val eta = CourierParsing.parseTime(node.firstString("expectedDeliveryDate"))

        val contentFingerprint = CourierParsing.fingerprintOf(
            status.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Ekart,
                status = status,
                events = events,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }
}
