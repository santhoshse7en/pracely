package com.pracely.courier.dtdc

import com.pracely.courier.api.CourierParsing.boolean
import com.pracely.courier.api.CourierParsing.fingerprintOf
import com.pracely.courier.api.CourierParsing.jsonArrayOrNull
import com.pracely.courier.api.CourierParsing.jsonObjectOrNull
import com.pracely.courier.api.CourierParsing.string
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
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Maps Pracely thin-proxy DTDC JSON → [TrackingSnapshot].
 *
 * Contract: `proxy/README.md` (`ok` + canonical `status` + `events[]`).
 */
class DtdcResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    @Suppress("LongMethod", "ReturnCount", "CyclomaticComplexMethod")
    fun map(trackingNumber: TrackingNumber, body: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val root = runCatching { json.parseToJsonElement(body) }.getOrElse {
            return Outcome.Failure(DomainError.Parse("Invalid JSON from DTDC proxy"))
        }
        if (root !is JsonObject) {
            return Outcome.Failure(DomainError.Parse("Unexpected DTDC proxy payload"))
        }

        if (root.boolean("ok") == false) {
            return mapFailure(root)
        }

        val statusRaw = root.string("statusRaw") ?: root.string("status")
        val rollup = DtdcStatusMapper.map(root.string("status") ?: statusRaw)

        val eventsArray = root["events"]?.jsonArrayOrNull() ?: JsonArray(emptyList())
        val events = eventsArray.mapNotNull { el ->
            val obj = el.jsonObjectOrNull() ?: return@mapNotNull null
            val raw = obj.string("statusRaw") ?: obj.string("status")
            val status = DtdcStatusMapper.map(obj.string("status") ?: raw)
            val description = obj.string("description")?.takeIf { it.isNotBlank() }
                ?: raw?.takeIf { it.isNotBlank() }
                ?: "Update"
            val location = obj.string("location")?.trim()?.ifBlank { null }
            val eventTime = obj["eventTimeEpochMillis"]?.jsonPrimitive?.longOrNull
            val fingerprint = fingerprintOf(
                raw,
                description,
                location,
                eventTime?.toString(),
            )
            TrackingSnapshotEvent(
                eventTimeEpochMillis = eventTime,
                status = status,
                rawStatus = raw,
                description = description.trim(),
                location = location,
                fingerprint = fingerprint,
            )
        }.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }

        val lastEventStatus = events.lastOrNull()?.status ?: CanonicalStatus.UNKNOWN
        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) rollup else lastEventStatus

        if (events.isEmpty() && effectiveStatus == CanonicalStatus.UNKNOWN && statusRaw.isNullOrBlank()) {
            return Outcome.Failure(DomainError.NotFound("Shipment not found on DTDC"))
        }

        val eta = root["etaEpochMillis"]?.jsonPrimitive?.longOrNull
        val fetched = root["fetchedAtEpochMillis"]?.jsonPrimitive?.longOrNull ?: fetchedAt
        val contentFingerprint = fingerprintOf(
            effectiveStatus.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Dtdc,
                status = effectiveStatus,
                events = events.ifEmpty {
                    listOf(
                        TrackingSnapshotEvent(
                            eventTimeEpochMillis = fetched,
                            status = effectiveStatus,
                            rawStatus = statusRaw,
                            description = statusRaw?.takeIf { it.isNotBlank() } ?: effectiveStatus.name,
                            location = null,
                            fingerprint = contentFingerprint,
                        ),
                    )
                },
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetched,
            ),
        )
    }

    private fun mapFailure(root: JsonObject): Outcome.Failure {
        val code = root.string("error").orEmpty().lowercase()
        val message = root.string("message") ?: "DTDC proxy error"
        return Outcome.Failure(
            when (code) {
                "not_found" -> DomainError.NotFound(message)
                "validation" -> DomainError.Validation(message)
                "blocked", "rate_limited" -> DomainError.Blocked(message)
                "misconfigured" -> DomainError.Unsupported(
                    "DTDC status opens on their website. Your shipment stays saved here.",
                )
                else -> DomainError.Network(message)
            },
        )
    }
}
