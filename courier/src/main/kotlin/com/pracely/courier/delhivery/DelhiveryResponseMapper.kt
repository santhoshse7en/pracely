package com.pracely.courier.delhivery

import com.pracely.courier.api.CourierParsing.boolean
import com.pracely.courier.api.CourierParsing.fingerprintOf
import com.pracely.courier.api.CourierParsing.jsonArrayOrNull
import com.pracely.courier.api.CourierParsing.jsonObjectOrNull
import com.pracely.courier.api.CourierParsing.obj
import com.pracely.courier.api.CourierParsing.parseTime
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
import kotlinx.serialization.json.JsonObject

/**
 * Pure JSON → [TrackingSnapshot] mapper for Delhivery public/web track payloads.
 * Tolerant of field-name drift across Delhivery surfaces.
 */
class DelhiveryResponseMapper(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {

    // Tolerant parsing of a drifting third-party payload is inherently branchy;
    // fixtures in src/test/resources/delhivery pin the behavior.
    @Suppress("LongMethod", "CyclomaticComplexMethod", "ReturnCount")
    fun map(trackingNumber: TrackingNumber, body: String, fetchedAt: Long): Outcome<TrackingSnapshot> {
        val root = runCatching { json.parseToJsonElement(body) }.getOrElse {
            return Outcome.Failure(DomainError.Parse("Invalid JSON from Delhivery"))
        }

        if (root is JsonObject) {
            val statusCode = root.string("statusCode")?.toIntOrNull()
            if (statusCode != null && statusCode != 200) {
                val errorMsg = root.string("message") ?: "Shipment not found"
                return when (statusCode) {
                    404 -> Outcome.Failure(DomainError.NotFound(errorMsg))
                    401, 403 -> Outcome.Failure(DomainError.Blocked(errorMsg))
                    429 -> Outcome.Failure(DomainError.Blocked("Delhivery rate limited this device"))
                    else -> Outcome.Failure(DomainError.Network("Delhivery HTTP $statusCode"))
                }
            }
            val errorMsg = root.string("error") ?: root.string("message")
            val success = root.boolean("success")
            if (success == false || (errorMsg != null && root["data"] == null && statusCode == null)) {
                return Outcome.Failure(DomainError.NotFound(errorMsg ?: "Shipment not found"))
            }
        }

        val shipmentNode = findShipmentNode(root)
            ?: return Outcome.Failure(DomainError.NotFound("No shipment data for this waybill"))

        val scans = extractScans(shipmentNode)
        val statusRaw = extractRollupRawStatus(shipmentNode)
            ?: scans.lastOrNull()?.let { it.scanText ?: it.instructions }
        val rollup = DelhiveryStatusMapper.map(statusRaw)

        val events = scans.mapIndexed { index, scan ->
            val status = DelhiveryStatusMapper.mapScanType(scan.scanType, scan.scanText, scan.instructions)
            val description = listOfNotNull(scan.instructions, scan.scanText, scan.scanType)
                .firstOrNull { it.isNotBlank() }
                ?: "Update"
            val location = scan.location
            val eventTime = parseTime(scan.dateTime)
            val fingerprint = fingerprintOf(
                scan.scanType,
                scan.scanText,
                scan.instructions,
                location,
                scan.dateTime,
            )
            TrackingSnapshotEvent(
                eventTimeEpochMillis = eventTime,
                status = status,
                rawStatus = scan.scanText ?: scan.scanType ?: scan.instructions,
                description = description.trim(),
                location = location?.trim()?.ifBlank { null },
                fingerprint = fingerprint,
            ) to index
        }.sortedBy { it.first.eventTimeEpochMillis ?: Long.MAX_VALUE }
            .map { it.first }

        // STATUS_SYSTEM.md §5: the provider's own rollup is authoritative when present;
        // the latest scan is only a fallback when the rollup can't be mapped.
        val lastEventStatus = events.lastOrNull()?.status ?: CanonicalStatus.UNKNOWN
        val effectiveStatus = if (rollup != CanonicalStatus.UNKNOWN) rollup else lastEventStatus

        if (events.isEmpty() && effectiveStatus == CanonicalStatus.UNKNOWN && statusRaw.isNullOrBlank()) {
            return Outcome.Failure(DomainError.NotFound("Waybill not found on Delhivery"))
        }

        val eta = parseTime(
            shipmentNode.string("expectedDeliveryDate")
                ?: shipmentNode.string("ExpectedDeliveryDate")
                ?: shipmentNode.string("promisedDeliveryDate"),
        )

        val contentFingerprint = fingerprintOf(
            effectiveStatus.name,
            events.joinToString("|") { it.fingerprint },
            eta?.toString(),
        )

        return Outcome.Success(
            TrackingSnapshot(
                trackingNumber = trackingNumber,
                courierId = CourierId.Delhivery,
                status = effectiveStatus,
                events = events.ifEmpty {
                    listOf(
                        TrackingSnapshotEvent(
                            eventTimeEpochMillis = fetchedAt,
                            status = effectiveStatus,
                            rawStatus = statusRaw,
                            description = statusRaw?.takeIf { it.isNotBlank() } ?: effectiveStatus.name,
                            location = shipmentNode.string("statusLocation")
                                ?: shipmentNode.obj("status")?.string("statusLocation"),
                            fingerprint = contentFingerprint,
                        ),
                    )
                },
                etaEpochMillis = eta,
                contentFingerprint = contentFingerprint,
                fetchedAtEpochMillis = fetchedAt,
            ),
        )
    }

    private fun findShipmentNode(root: JsonElement): JsonObject? {
        if (root is JsonObject) {
            root["data"]?.let { data ->
                when (data) {
                    is JsonArray -> data.firstOrNull()?.jsonObjectOrNull()
                    is JsonObject -> data
                    else -> null
                }?.let { return it }
            }
            root["ShipmentData"]?.jsonArrayOrNull()?.firstOrNull()
                ?.jsonObjectOrNull()
                ?.obj("Shipment")
                ?.let { return it }
            if (root.containsKey("scans") || root.containsKey("Scans") ||
                root.containsKey("status") || root.containsKey("trackingStates")
            ) {
                return root
            }
        }
        return null
    }

    @Suppress("ReturnCount") // Field-name fallback chain across API surfaces.
    private fun extractRollupRawStatus(shipmentNode: JsonObject): String? {
        shipmentNode.string("deliveryPillLabel")?.takeIf { it.isNotBlank() }?.let { return it }
        shipmentNode.string("hqStatus")?.takeIf { it.isNotBlank() }?.let { hq ->
            return when (hq.uppercase()) {
                "DTO" -> "Returned"
                else -> hq
            }
        }
        val flow = shipmentNode.string("currentFlow")
        shipmentNode.obj("status")?.let { statusObj ->
            val instructions = statusObj.string("instructions")
            val internal = statusObj.string("status")
            if (flow.equals("Reverse", ignoreCase = true)) {
                return instructions ?: internal
            }
            return internal ?: instructions
        }
        shipmentNode["trackingStates"]?.jsonArrayOrNull()
            ?.lastOrNull()
            ?.jsonObjectOrNull()
            ?.string("label")
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }

        return shipmentNode.string("status")
            ?: shipmentNode.obj("status")?.string("status")
            ?: shipmentNode.obj("Status")?.string("Status")
    }

    @Suppress("CyclomaticComplexMethod") // Field-name fallback chains across API surfaces.
    private fun extractScans(node: JsonObject): List<ScanRow> {
        val direct = node["scans"]?.jsonArrayOrNull()
            ?: node["Scans"]?.jsonArrayOrNull()
        if (direct != null) return parseScanRows(direct)

        val states = node["trackingStates"]?.jsonArrayOrNull() ?: return emptyList()
        return states.flatMap { stateEl ->
            val state = stateEl.jsonObjectOrNull() ?: return@flatMap emptyList()
            val nested = state["scans"]?.jsonArrayOrNull() ?: return@flatMap emptyList()
            parseScanRows(nested)
        }
    }

    @Suppress("CyclomaticComplexMethod") // Field-name fallback chains across API surfaces.
    private fun parseScanRows(array: JsonArray): List<ScanRow> =
        array.mapNotNull { el ->
            val obj = el.jsonObjectOrNull() ?: return@mapNotNull null
            val detail = obj.obj("ScanDetail") ?: obj
            ScanRow(
                dateTime = detail.string("scanDateTime")
                    ?: detail.string("ScanDateTime")
                    ?: detail.string("StatusDateTime")
                    ?: detail.string("timestamp"),
                scanType = detail.string("scanType") ?: detail.string("ScanType"),
                scanText = detail.string("scan")
                    ?: detail.string("Scan")
                    ?: detail.string("status")
                    ?: detail.string("Status"),
                instructions = detail.string("scanNslRemark")
                    ?: detail.string("Instructions")
                    ?: detail.string("instructions")
                    ?: detail.string("remark"),
                location = detail.string("cityLocation")
                    ?: detail.string("ScannedLocation")
                    ?: detail.string("scannedLocation")
                    ?: detail.string("location"),
            )
        }

    private data class ScanRow(
        val dateTime: String?,
        val scanType: String?,
        val scanText: String?,
        val instructions: String?,
        val location: String?,
    )
}
