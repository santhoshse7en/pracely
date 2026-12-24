package com.pracely.courier.ekart

import com.pracely.courier.api.CourierParsing
import com.pracely.courier.api.CourierParsing.array
import com.pracely.courier.api.CourierParsing.firstString
import com.pracely.courier.api.CourierParsing.jsonObjectOrNull
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.model.TrackingSnapshotEvent
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Pure JSON → [TrackingSnapshot] mapper for Ekart `getTrackingDetails` payloads.
 * Tolerant of field drift; an HTML body (SPA shell / anti-bot page) maps to Parse
 * failure so the coordinator can fall back gracefully.
 */
class EkartResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    // Tolerant parsing of a drifting third-party payload is inherently branchy;
    // fixtures in src/test/resources/ekart pin the behavior.
    @Suppress("LongMethod", "CyclomaticComplexMethod", "ReturnCount")
    fun map(trackingNumber: TrackingNumber, body: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val trimmed = body.trim()
        if (trimmed.startsWith("<")) {
            return Outcome.Failure(DomainError.Parse("Ekart returned a web page instead of tracking data"))
        }
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Ekart"))

        val node = root.obj("data") ?: root
        val error = node.firstString("error", "errorMessage", "message")
        val eventsArray = node.array("shipmentTrackingDetails")
            ?: node.array("trackingDetails")
            ?: node.array("scans")
            ?: node.array("history")

        if (eventsArray == null || eventsArray.isEmpty()) {
            return Outcome.Failure(DomainError.NotFound(error ?: "Tracking ID not found on Ekart"))
        }

        val events = eventsArray.mapNotNull { element ->
            val scan = element.jsonObjectOrNull() ?: return@mapNotNull null
            val text = scan.firstString("statusDetails", "statusDescription", "status", "remark", "scan")
                ?: return@mapNotNull null
            val location = scan.firstString("city", "place", "location", "hubName")
            val date = scan.firstString("date", "statusDate", "eventDate")
            val time = scan.firstString("time", "statusTime", "eventTime")
            val eventTime = CourierParsing.parseTime(
                scan.firstString("ctUpdatedAt", "timestamp", "dateTime", "updatedAt"),
            ) ?: CourierParsing.parseTime(date, time)

            TrackingSnapshotEvent(
                eventTimeEpochMillis = eventTime,
                status = EkartStatusMapper.map(text),
                rawStatus = text,
                description = text.trim(),
                location = location?.trim()?.ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(text, location, date, time),
            )
        }.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }

        if (events.isEmpty()) {
            return Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Ekart"))
        }

        // STATUS_SYSTEM.md §5: provider rollup wins; last scan is the fallback.
        val rollupRaw = node.firstString("shipmentStatus", "currentStatus", "status")
        val rollup = EkartStatusMapper.map(rollupRaw)
        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            events.last().status
        }

        val eta = CourierParsing.parseTime(
            node.firstString("expectedDeliveryDate", "promiseDeliveryDate", "edd"),
        )

        val contentFingerprint = CourierParsing.fingerprintOf(
            effectiveStatus.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Ekart,
                status = effectiveStatus,
                events = events,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()
}
