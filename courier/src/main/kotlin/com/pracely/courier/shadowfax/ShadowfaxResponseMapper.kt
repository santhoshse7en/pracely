package com.pracely.courier.shadowfax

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

/**
 * Maps Shadowfax consumer track JSON (`GET …/web_app/delivery/track/{AWB}/`)
 * into [TrackingSnapshot].
 *
 * Timeline events live in `data[]` with parallel `sub_status` / `time` arrays.
 * Rollup prefers `order_details.status_id`, then `final_status`.
 */
class ShadowfaxResponseMapper(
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
                DomainError.Parse("Shadowfax returned a web page instead of tracking data"),
            )
        }
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Shadowfax"))

        val message = root.firstString("message", "detail", "error", "errorMessage")
        val order = root.obj("order_details") ?: root.obj("orderDetails")
        val eventsArray = root.array("data") ?: root.array("history") ?: root.array("scans")

        val notFound = message?.contains("no delivery", ignoreCase = true) == true ||
            message?.contains("not exist", ignoreCase = true) == true ||
            message?.contains("not found", ignoreCase = true) == true

        if (notFound && (eventsArray == null || eventsArray.isEmpty()) && order == null) {
            return Outcome.Failure(DomainError.NotFound(message ?: "Tracking ID not found on Shadowfax"))
        }

        val events = buildEvents(eventsArray)
        val rollupRaw = order?.firstString("status_id", "statusId", "final_status", "finalStatus", "status")
            ?: root.firstString("status", "final_status")
        val rollup = ShadowfaxStatusMapper.map(rollupRaw)

        val synthesized = if (events.isEmpty()) {
            val text = order?.firstString("final_status", "status_id", "remarks")
                ?: message
            if (!text.isNullOrBlank() && !notFound) {
                listOf(
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = null,
                        status = ShadowfaxStatusMapper.map(text),
                        rawStatus = text,
                        description = text.trim(),
                        location = null,
                        fingerprint = CourierParsing.fingerprintOf(text),
                    ),
                )
            } else {
                emptyList()
            }
        } else {
            events
        }

        if (synthesized.isEmpty()) {
            return if (notFound || message != null) {
                Outcome.Failure(DomainError.NotFound(message ?: "Tracking ID not found on Shadowfax"))
            } else {
                Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Shadowfax"))
            }
        }

        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            // Prefer return language from the latest sub-status when rollup is weak.
            val lastDesc = synthesized.last().description
            val fromLast = ShadowfaxStatusMapper.map(lastDesc)
            if (fromLast != CanonicalStatus.UNKNOWN) fromLast else synthesized.last().status
        }

        // If rollup says FAILED but latest text is clearly RTO, prefer return-in-progress.
        val adjusted = adjustReturnVsFailed(effectiveStatus, synthesized)

        val eta = CourierParsing.parseTime(
            order?.firstString("exp_delivery_date", "expectedDeliveryDate", "edd", "EDD"),
        )

        val contentFingerprint = CourierParsing.fingerprintOf(
            adjusted.name,
            synthesized.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Shadowfax,
                status = adjusted,
                events = synthesized,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    private fun buildEvents(eventsArray: JsonArray?): List<TrackingSnapshotEvent> {
        if (eventsArray == null) return emptyList()
        val out = mutableListOf<TrackingSnapshotEvent>()
        for (element in eventsArray) {
            val row = element.jsonObjectOrNull() ?: continue
            val main = row.firstString("main_status", "mainStatus", "status", "label")
            val subs = stringList(row.array("sub_status") ?: row.array("subStatus"))
            val times = stringList(row.array("time") ?: row.array("times") ?: row.array("timestamps"))

            if (subs.isEmpty()) {
                if (main.isNullOrBlank()) continue
                val whenRaw = times.firstOrNull() ?: row.firstString("time", "timestamp", "date")
                out += TrackingSnapshotEvent(
                    eventTimeEpochMillis = CourierParsing.parseTime(whenRaw),
                    status = ShadowfaxStatusMapper.map(main),
                    rawStatus = main,
                    description = main.trim(),
                    location = null,
                    fingerprint = CourierParsing.fingerprintOf(main, whenRaw),
                )
                continue
            }

            for (i in subs.indices) {
                val sub = subs[i]
                val whenRaw = times.getOrNull(i)
                val description = if (!main.isNullOrBlank() && !sub.equals(main, ignoreCase = true)) {
                    "$main — $sub"
                } else {
                    sub
                }
                // Prefer sub-status semantics (often richer: RTO reason) over main.
                val status = run {
                    val fromSub = ShadowfaxStatusMapper.map(sub)
                    if (fromSub != CanonicalStatus.UNKNOWN) fromSub else ShadowfaxStatusMapper.map(main)
                }
                out += TrackingSnapshotEvent(
                    eventTimeEpochMillis = CourierParsing.parseTime(whenRaw),
                    status = status,
                    rawStatus = sub,
                    description = description.trim(),
                    location = null,
                    fingerprint = CourierParsing.fingerprintOf(main, sub, whenRaw),
                )
            }
        }
        return out.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }

    private fun adjustReturnVsFailed(
        status: CanonicalStatus,
        events: List<TrackingSnapshotEvent>,
    ): CanonicalStatus {
        if (status != CanonicalStatus.FAILED) return status
        val joined = events.takeLast(3).joinToString(" ") { it.description }.lowercase()
        return if (joined.contains("return") || joined.contains("rto")) {
            CanonicalStatus.RETURN_IN_PROGRESS
        } else {
            status
        }
    }

    private fun stringList(array: JsonArray?): List<String> {
        if (array == null) return emptyList()
        return array.mapNotNull { el ->
            runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: el.jsonObjectOrNull()?.firstString("text", "value", "label")
        }
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()
}
