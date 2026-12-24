package com.pracely.courier.valmo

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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Maps Valmo public track JSON (`GET /api/valmo-web/track-order`) into
 * [TrackingSnapshot].
 *
 * Shape mirrors the consumer SPA at valmo.in/track:
 * - `main_status.status` → rollup (`ORDER_*` enums)
 * - `tracking[]` (+ nested `sub_status_list`) → detailed timeline
 * - `timeline[]` → coarse milestone fallback
 */
class ValmoResponseMapper(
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
                DomainError.Parse("Valmo returned a web page instead of tracking data"),
            )
        }
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Valmo"))

        val success = root["success"]?.jsonPrimitive?.booleanOrNull
        val remarks = root.firstString("remarks", "error", "message", "errorMessage")
        val main = root.obj("main_status") ?: root.obj("mainStatus")
        val tracking = root.array("tracking")
        val timeline = root.array("timeline")

        val invalid = success == false ||
            remarks?.contains("invalid", ignoreCase = true) == true ||
            remarks?.contains("not found", ignoreCase = true) == true

        if (invalid && main == null &&
            (tracking == null || tracking.isEmpty()) &&
            (timeline == null || timeline.isEmpty())
        ) {
            return Outcome.Failure(
                DomainError.NotFound(remarks ?: "Tracking ID not found on Valmo"),
            )
        }

        val events = buildEvents(tracking).ifEmpty { buildEvents(timeline) }
        val rollupRaw = main?.firstString("status", "display_name", "displayName")
            ?: root.firstString("status")
        val rollup = ValmoStatusMapper.map(rollupRaw)

        val synthesized = if (events.isEmpty()) {
            val text = main?.firstString("description", "display_name", "displayName")
                ?: remarks
            if (!text.isNullOrBlank() && success != false) {
                listOf(
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = null,
                        status = ValmoStatusMapper.map(rollupRaw ?: text),
                        rawStatus = rollupRaw ?: text,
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
            return if (invalid || remarks != null) {
                Outcome.Failure(DomainError.NotFound(remarks ?: "Tracking ID not found on Valmo"))
            } else {
                Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Valmo"))
            }
        }

        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            synthesized.last().status
        }

        val contentFingerprint = CourierParsing.fingerprintOf(
            effectiveStatus.name,
            synthesized.joinToString("|") { it.fingerprint },
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Valmo,
                status = effectiveStatus,
                events = synthesized,
                etaEpochMillis = null,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    private fun buildEvents(rows: JsonArray?): List<TrackingSnapshotEvent> {
        if (rows == null) return emptyList()
        val out = mutableListOf<TrackingSnapshotEvent>()
        for (element in rows) {
            val row = element.jsonObjectOrNull() ?: continue
            val complete = row.bool("is_complete") ?: row.bool("isComplete")
            val current = row.bool("is_current") ?: row.bool("isCurrent")
            // Skip future placeholder milestones the SPA greys out.
            if (complete == false && current != true) continue

            val subs = row.array("sub_status_list") ?: row.array("subStatusList")
            if (subs != null && subs.isNotEmpty()) {
                for (subEl in subs) {
                    val sub = subEl.jsonObjectOrNull() ?: continue
                    val subComplete = sub.bool("is_complete") ?: sub.bool("isComplete")
                    val subCurrent = sub.bool("is_current") ?: sub.bool("isCurrent")
                    if (subComplete == false && subCurrent != true) continue
                    out += eventFrom(sub, fallbackStatus = row.firstString("status"))
                }
                // Also keep the parent milestone when it has a distinct label.
                if (complete == true || current == true) {
                    val parent = eventFrom(row)
                    if (out.none { it.fingerprint == parent.fingerprint }) {
                        out += parent
                    }
                }
                continue
            }

            out += eventFrom(row)
        }
        return out.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }

    private fun eventFrom(
        row: JsonObject,
        fallbackStatus: String? = null,
    ): TrackingSnapshotEvent {
        val statusRaw = row.firstString("status") ?: fallbackStatus
        val display = row.firstString("display_name", "displayName", "description", "status")
            ?: statusRaw.orEmpty()
        val whenRaw = row.epochOrString("date", "time", "timestamp", "event_time")
        return TrackingSnapshotEvent(
            eventTimeEpochMillis = CourierParsing.parseTime(whenRaw),
            status = ValmoStatusMapper.map(statusRaw ?: display),
            rawStatus = statusRaw ?: display,
            description = display.trim(),
            location = row.firstString("location", "hub", "city"),
            fingerprint = CourierParsing.fingerprintOf(statusRaw, display, whenRaw),
        )
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()

    private fun JsonObject.bool(key: String): Boolean? =
        this[key]?.jsonPrimitive?.booleanOrNull

    /** Accepts epoch millis/seconds numbers or date strings. */
    private fun JsonObject.epochOrString(vararg keys: String): String? {
        for (key in keys) {
            val el = this[key] ?: continue
            val prim = runCatching { el.jsonPrimitive }.getOrNull() ?: continue
            prim.longOrNull?.let { return it.toString() }
            prim.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }
}
