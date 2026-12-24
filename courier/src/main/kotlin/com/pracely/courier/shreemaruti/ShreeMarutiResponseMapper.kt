package com.pracely.courier.shreemaruti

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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Maps Shree Maruti / SMILe public tracking JSON
 * (`GET …/tracking/v2/{awb}`) into [TrackingSnapshot].
 *
 * Timeline: `statuses[]` with `status` + `statusTimestamp` (epoch millis).
 * Empty JSON array `[]` means not found.
 */
class ShreeMarutiResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    @Suppress("LongMethod", "CyclomaticComplexMethod", "ReturnCount")
    fun map(
        trackingNumber: TrackingNumber,
        body: String,
        fetchedAt: Long,
    ): Outcome<TrackingSnapshot> {
        val trimmed = body.trim()
        if (trimmed.startsWith("<")) {
            return Outcome.Failure(
                DomainError.Parse("Shree Maruti returned a web page instead of tracking data"),
            )
        }

        // Not found: bare `[]`
        if (trimmed == "[]") {
            return Outcome.Failure(DomainError.NotFound("Tracking ID not found on Shree Maruti"))
        }

        val rootElement = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Shree Maruti"))

        if (rootElement is JsonArray) {
            return if (rootElement.isEmpty()) {
                Outcome.Failure(DomainError.NotFound("Tracking ID not found on Shree Maruti"))
            } else {
                Outcome.Failure(DomainError.Parse("Unexpected array response from Shree Maruti"))
            }
        }

        val root = rootElement.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Shree Maruti"))

        val statuses = root.array("statuses")
        val order = root.obj("orderInformation") ?: root.obj("order_information")
        val events = buildEvents(statuses)

        if (events.isEmpty()) {
            val hint = order?.firstString("trackingId", "orderId")
            return if (hint.isNullOrBlank() && statuses != null && statuses.isEmpty()) {
                Outcome.Failure(DomainError.NotFound("Tracking ID not found on Shree Maruti"))
            } else if (hint != null) {
                // order shell without scans yet
                val created = CourierParsing.parseTime(order.firstString("createdAt", "created_at"))
                Outcome.Success(
                    TrackingSnapshot(
                        trackingNumber = trackingNumber,
                        courierId = CourierId.ShreeMaruti,
                        status = CanonicalStatus.CREATED,
                        events = listOf(
                            TrackingSnapshotEvent(
                                eventTimeEpochMillis = created,
                                status = CanonicalStatus.CREATED,
                                rawStatus = "created",
                                description = "Shipment registered",
                                location = null,
                                fingerprint = CourierParsing.fingerprintOf("created", hint),
                            ),
                        ),
                        etaEpochMillis = null,
                        contentFingerprint = CourierParsing.fingerprintOf("CREATED", hint),
                        fetchedAtEpochMillis = fetchedAt,
                    ),
                )
            } else {
                Outcome.Failure(DomainError.NotFound("Tracking ID not found on Shree Maruti"))
            }
        } else {
            val rollup = events.last().status
            val contentFingerprint = CourierParsing.fingerprintOf(
                rollup.name,
                events.joinToString("|") { it.fingerprint },
            )
            return Outcome.Success(
                TrackingSnapshot(
                    trackingNumber = trackingNumber,
                    courierId = CourierId.ShreeMaruti,
                    status = rollup,
                    events = events,
                    etaEpochMillis = null,
                    contentFingerprint = contentFingerprint,
                    fetchedAtEpochMillis = fetchedAt,
                ),
            )
        }
    }

    private fun buildEvents(statuses: JsonArray?): List<TrackingSnapshotEvent> {
        if (statuses == null) return emptyList()
        val out = mutableListOf<TrackingSnapshotEvent>()
        for (element in statuses) {
            val row = element.jsonObjectOrNull() ?: continue
            val statusRaw = row.firstString("status", "event", "category") ?: continue
            val description = ShreeMarutiStatusMapper.displayLabel(statusRaw)
            val whenMillis = row.epochMillis("statusTimestamp", "status_timestamp")
                ?: CourierParsing.parseTime(row.firstString("createdAt", "updatedAt", "timestamp"))
            val location = row.firstString("location")
            out += TrackingSnapshotEvent(
                eventTimeEpochMillis = whenMillis,
                status = ShreeMarutiStatusMapper.map(statusRaw),
                rawStatus = statusRaw,
                description = description.ifBlank { statusRaw },
                location = location?.trim()?.ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(statusRaw, description, whenMillis?.toString(), location),
            )
        }
        return out.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()

    private fun JsonObject.epochMillis(vararg keys: String): Long? {
        for (key in keys) {
            val el = this[key] ?: continue
            el.jsonPrimitive.longOrNull?.let { return it }
            el.jsonPrimitive.contentOrNull?.toLongOrNull()?.let { return it }
        }
        return null
    }
}
