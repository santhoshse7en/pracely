package com.pracely.courier.zopoxo

import com.pracely.courier.api.CourierParsing
import com.pracely.courier.api.CourierParsing.firstString
import com.pracely.courier.api.CourierParsing.jsonObjectOrNull
import com.pracely.courier.api.CourierParsing.obj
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/**
 * Pure JSON mappers for the three Zopoxo lookups. Every reply has `success` and
 * `result`. Anything else fails as Parse, never as "not found".
 */
class ZopoxoResponseMapper {

    /** `result` is a link to the package, which carries the shop's code. It is empty for an unknown number. */
    fun shopCode(body: String): Outcome<String> {
        val link = reply(body)?.string("result") ?: return unreadable()
        if (link.isBlank()) return Outcome.Failure(DomainError.NotFound("Number not found on Zopoxo"))
        val code = SHOP_CODE.find(link)?.groupValues?.get(1) ?: return unreadable()
        return Outcome.Success(code)
    }

    fun shopNumber(body: String): Outcome<String> {
        val number = reply(body)?.obj("result")?.string("tenantID")?.takeIf { it.toLongOrNull() != null }
            ?: return unreadable()
        return Outcome.Success(number)
    }

    /** No scans means the parcel is booked and hasn't moved, because Zopoxo already knew its number. */
    @Suppress("ReturnCount") // Guard clauses, one per kind of reply.
    fun map(trackingNumber: TrackingNumber, body: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val scans = when (val result = reply(body)?.get("result")) {
            is JsonArray -> result
            JsonNull -> JsonArray(emptyList())
            else -> return unreadable()
        }
        val events = scans.mapNotNull(::event).distinctBy { it.fingerprint }.asReversed().let { oldestFirst ->
            // Zopoxo's own order is kept when a date can't be read.
            if (oldestFirst.all { it.eventTimeEpochMillis != null }) {
                oldestFirst.sortedBy { it.eventTimeEpochMillis }
            } else {
                oldestFirst
            }
        }
        if (events.isEmpty() && scans.isNotEmpty()) return unreadable()

        val status = events.lastOrNull()?.status ?: CanonicalStatus.UNKNOWN
        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Zopoxo,
                status = status,
                events = events,
                etaEpochMillis = null,
                contentFingerprint = CourierParsing.fingerprintOf(
                    status.name,
                    events.joinToString("|") { it.fingerprint },
                ),
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    /** `createAt` is the time of the lookup, not of the scan, so only `activityDate` counts. */
    private fun event(element: JsonElement): TrackingSnapshotEvent? {
        val scan = element.jsonObjectOrNull() ?: return null
        val activity = scan.firstString("activity", "message")?.trim() ?: return null
        val location = scan.string("location")?.trim()?.ifBlank { null }
        val date = scan.string("activityDate")
        return TrackingSnapshotEvent(
            eventTimeEpochMillis = CourierParsing.parseTime(date),
            status = ZopoxoStatusMapper.map(activity),
            rawStatus = activity,
            description = activity,
            location = location,
            fingerprint = CourierParsing.fingerprintOf(activity, location, date),
        )
    }

    private fun reply(body: String): JsonObject? =
        runCatching { Json.parseToJsonElement(body) }.getOrNull()?.jsonObjectOrNull()
            ?.takeIf { it.string("success") == "true" }

    private fun unreadable(): Outcome.Failure =
        Outcome.Failure(DomainError.Parse("Couldn't read tracking details from Zopoxo"))

    private companion object {
        val SHOP_CODE = Regex("[?&]guid=([0-9a-f-]{36})(?![0-9a-f-])", RegexOption.IGNORE_CASE)
    }
}
