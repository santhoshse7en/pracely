package com.pracely.courier.gati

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

/**
 * Maps Gati public mobile JSON (`POST …/GatijsonDktTrack3.jsp`) into
 * [TrackingSnapshot].
 *
 * Timeline lives in `dktInfo[].TRANSIT_DTLS` (newest-first from the API);
 * rollup prefers `docketStatus`.
 */
class GatiResponseMapper(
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
        courierId: CourierId = CourierId.Gati,
    ): Outcome<TrackingSnapshot> {
        val trimmed = body.trim()
        if (trimmed.startsWith("<")) {
            return Outcome.Failure(
                DomainError.Parse("Gati returned a web page instead of tracking data"),
            )
        }
        val root = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Gati"))

        val topResult = root.firstString("result")
        val topErr = root.firstString("errmsg", "error", "message")
        val dktInfo = root.array("dktInfo") ?: root.array("dktinfo")

        if (topResult.equals("failed", ignoreCase = true) &&
            (dktInfo == null || dktInfo.isEmpty())
        ) {
            return Outcome.Failure(
                DomainError.NotFound(topErr?.trim()?.ifBlank { null } ?: "Docket not found on Gati"),
            )
        }

        val info = dktInfo?.firstOrNull()?.jsonObjectOrNull()
            ?: return Outcome.Failure(DomainError.NotFound("Docket not found on Gati"))

        val infoResult = info.firstString("result")
        val infoErr = info.firstString("errmsg", "error", "message")
        if (infoResult.equals("failed", ignoreCase = true) ||
            infoErr?.contains("docket", ignoreCase = true) == true ||
            infoErr?.contains("check", ignoreCase = true) == true
        ) {
            return Outcome.Failure(
                DomainError.NotFound(
                    infoErr?.trim()?.ifBlank { null } ?: "Docket not found on Gati",
                ),
            )
        }

        val transit = info.array("TRANSIT_DTLS")
            ?: info.array("transit_dtls")
            ?: info.array("TransitDetails")
            ?: info.array("transitStatus")
        val events = buildEvents(transit)

        val rollupRaw = info.firstString("docketStatus", "docket_status", "status")
        val rollup = GatiStatusMapper.map(rollupRaw)

        val synthesized = if (events.isEmpty()) {
            val text = rollupRaw ?: info.firstString("GARemarks", "ReceiversRemarks")
            if (!text.isNullOrBlank()) {
                listOf(
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = CourierParsing.parseTime(
                            info.firstString("bookedDateTime", "booked_date_time"),
                        ),
                        status = GatiStatusMapper.map(text),
                        rawStatus = text,
                        description = text.trim(),
                        location = info.firstString("deliveryStation", "bookingStation"),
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
            return Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Gati"))
        }

        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            synthesized.last().status
        }

        val eta = CourierParsing.parseTime(info.firstString("assuredDlyDate", "assured_dly_date", "edd"))

        val contentFingerprint = CourierParsing.fingerprintOf(
            effectiveStatus.name,
            synthesized.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = courierId,
                status = effectiveStatus,
                events = synthesized,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    private fun buildEvents(transit: JsonArray?): List<TrackingSnapshotEvent> {
        if (transit == null) return emptyList()
        val out = mutableListOf<TrackingSnapshotEvent>()
        for (element in transit) {
            val row = element.jsonObjectOrNull() ?: continue
            val statusRaw = row.firstString(
                "intransitStatus",
                "inTransitStatus",
                "status",
                "milestonecode",
                "milestoneCode",
            )
            val description = row.firstString(
                "intransitStatus",
                "inTransitStatus",
                "status",
                "remarks",
            ) ?: statusRaw ?: continue
            val date = row.firstString("intransitDate", "inTransitDate", "date")
            val time = row.firstString("intransitTime", "inTransitTime", "time")
            val location = row.firstString(
                "intransitLocation",
                "inTransitLocation",
                "location",
                "station",
            )
            val whenMillis = CourierParsing.parseTime(date, time) ?: CourierParsing.parseTime(date)
            val code = row.firstString("milestonecode", "milestoneCode")
            val status = run {
                val fromText = GatiStatusMapper.map(description)
                if (fromText != CanonicalStatus.UNKNOWN) fromText else GatiStatusMapper.map(code)
            }
            out += TrackingSnapshotEvent(
                eventTimeEpochMillis = whenMillis,
                status = status,
                rawStatus = statusRaw ?: description,
                description = description.trim(),
                location = location?.trim()?.ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(statusRaw, description, date, time, location),
            )
        }
        // API returns newest-first; timeline expects chronological ascending.
        return out.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }
}
