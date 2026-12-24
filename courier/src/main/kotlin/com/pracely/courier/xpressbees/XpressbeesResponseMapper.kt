package com.pracely.courier.xpressbees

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

/**
 * Maps Xpressbees public track JSON (list + history) into [TrackingSnapshot].
 *
 * List: `POST /api/tracking` → domestic/international rows.
 * History: `GET /api/tracking/{shippingId}` → milestone / scan `data[]`.
 */
class XpressbeesResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    @Suppress("LongMethod", "CyclomaticComplexMethod", "ReturnCount")
    fun map(
        trackingNumber: TrackingNumber,
        historyBody: String,
        listBody: String? = null,
        fetchedAt: Long,
    ): Outcome<TrackingSnapshot> {
        val historyTrimmed = historyBody.trim()
        if (historyTrimmed.startsWith("<")) {
            return Outcome.Failure(DomainError.Parse("Xpressbees returned a web page instead of tracking data"))
        }

        val historyRoot = parseObject(historyTrimmed)
            ?: return Outcome.Failure(DomainError.Parse("Invalid JSON from Xpressbees history"))

        val message = historyRoot.firstString("message", "error", "errorMessage")
        val eventsArray = historyRoot.array("data")
            ?: historyRoot.array("history")
            ?: historyRoot.array("scans")
            ?: historyRoot.obj("data")?.array("data")

        val listRoot = listBody?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("<") }
            ?.let { parseObject(it) }
        val listRow = findListRow(listRoot, trackingNumber.value)

        if ((eventsArray == null || eventsArray.isEmpty()) && listRow == null) {
            val err = message ?: listRoot?.firstString("message", "error")
            return Outcome.Failure(DomainError.NotFound(err ?: "Tracking ID not found on Xpressbees"))
        }

        val events = buildEvents(eventsArray).ifEmpty {
            val statusText = listRow?.firstString("status", "Status") ?: message
            if (statusText.isNullOrBlank()) {
                emptyList()
            } else {
                listOf(
                    TrackingSnapshotEvent(
                        eventTimeEpochMillis = null,
                        status = XpressbeesStatusMapper.map(statusText),
                        rawStatus = statusText,
                        description = statusText.trim(),
                        location = listRow?.firstString("origin", "Origin", "location"),
                        fingerprint = CourierParsing.fingerprintOf(statusText),
                    ),
                )
            }
        }

        if (events.isEmpty()) {
            return Outcome.Failure(DomainError.Parse("Couldn't read tracking events from Xpressbees"))
        }

        val rollupRaw = historyRoot.firstString("status", "Status", "currentStatus")
            ?: listRow?.firstString("status", "Status")
        val rollup = XpressbeesStatusMapper.map(rollupRaw)
        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) {
            rollup
        } else {
            events.last().status
        }

        val eta = CourierParsing.parseTime(
            historyRoot.firstString("EDD", "edd", "expectedDeliveryDate", "promiseDate"),
        ) ?: CourierParsing.parseTime(
            listRow?.firstString("EDD", "edd", "expectedDeliveryDate"),
        )

        val contentFingerprint = CourierParsing.fingerprintOf(
            effectiveStatus.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Xpressbees,
                status = effectiveStatus,
                events = events,
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    /** Extracts `shippingId` from a successful list response for the history GET. */
    fun shippingIdFromList(listBody: String, awb: String): String? {
        val root = parseObject(listBody.trim()) ?: return null
        return findListRow(root, awb)?.firstString(
            "shippingId",
            "ShippingID",
            "shippingID",
            "awbNo",
            "AWBNo",
            "awb",
        )
    }

    private fun buildEvents(eventsArray: JsonArray?): List<TrackingSnapshotEvent> {
        if (eventsArray == null) return emptyList()
        return eventsArray.mapNotNull { element ->
            val scan = element.jsonObjectOrNull() ?: return@mapNotNull null
            val text = scan.firstString("label", "status", "Status", "remark", "scan", "event")
                ?: return@mapNotNull null
            val location = scan.firstString("location", "Location", "city", "hub")
            val whenRaw = scan.firstString(
                "shipmentDate",
                "shipment_date",
                "dateTime",
                "eventDate",
                "timestamp",
                "date",
            )
            TrackingSnapshotEvent(
                eventTimeEpochMillis = CourierParsing.parseTime(whenRaw),
                status = XpressbeesStatusMapper.map(text),
                rawStatus = text,
                description = text.trim(),
                location = location?.trim()?.ifBlank { null },
                fingerprint = CourierParsing.fingerprintOf(text, location, whenRaw),
            )
        }.sortedBy { it.eventTimeEpochMillis ?: Long.MAX_VALUE }
    }

    @Suppress("ReturnCount") // Shape-probing returns on first match by design.
    private fun findListRow(root: JsonObject?, awb: String): JsonObject? {
        if (root == null) return null
        val data = root.obj("data") ?: root
        val pools = listOfNotNull(
            data.array("domestic"),
            data.array("international"),
            data.array("shipments"),
            root.array("domestic"),
            root.array("data"),
        )
        for (pool in pools) {
            for (element in pool) {
                val row = element.jsonObjectOrNull() ?: continue
                val id = row.firstString(
                    "shippingId",
                    "ShippingID",
                    "awbNo",
                    "AWBNo",
                    "awb",
                    "trackingId",
                )
                if (id != null && id.equals(awb, ignoreCase = true)) return row
                // Single-row responses often omit an exact AWB match field.
                if (pools.size == 1 && pool.size == 1) return row
            }
        }
        // Flat single shipment object.
        if (data.firstString("status", "Status") != null &&
            data.array("domestic") == null
        ) {
            return data
        }
        return null
    }

    private fun parseObject(body: String): JsonObject? =
        runCatching { json.parseToJsonElement(body) }.getOrNull()?.jsonObjectOrNull()

    private fun JsonObject.obj(key: String): JsonObject? = this[key]?.jsonObjectOrNull()
}
