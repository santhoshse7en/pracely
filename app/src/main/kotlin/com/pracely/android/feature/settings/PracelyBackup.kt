package com.pracely.android.feature.settings

import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/** Current on-disk backup schema. Bump when fields are removed or meaning changes. */
const val PRACELY_BACKUP_VERSION = 1

private val backupJson = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = true
    isLenient = true
}

private val fileDayFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

@Serializable
data class PracelyBackupFile(
    val version: Int = PRACELY_BACKUP_VERSION,
    @SerialName("exported_at") val exportedAt: Long,
    @SerialName("app_version") val appVersion: String,
    val shipments: List<BackupShipment> = emptyList(),
)

@Serializable
data class BackupShipment(
    @SerialName("tracking_number") val trackingNumber: String,
    @SerialName("courier_id") val courierId: String,
    val title: String? = null,
    @SerialName("merchant_id") val merchantId: String? = null,
    @SerialName("order_id") val orderId: String? = null,
    val status: String,
    val notes: String? = null,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
    @SerialName("eta_at") val etaAt: Long? = null,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("delivered_at") val deliveredAt: Long? = null,
    @SerialName("last_refreshed_at") val lastRefreshedAt: Long? = null,
    @SerialName("manual_delivered") val manualDelivered: Boolean = false,
    @SerialName("archived_at") val archivedAt: Long? = null,
    @SerialName("last_known_location") val lastKnownLocation: String? = null,
    @SerialName("notification_enabled") val notificationEnabled: Boolean = true,
    @SerialName("previous_tracking_number") val previousTrackingNumber: String? = null,
    @SerialName("successor_tracking_number") val successorTrackingNumber: String? = null,
    val events: List<BackupEvent> = emptyList(),
)

@Serializable
data class BackupEvent(
    @SerialName("event_time") val eventTime: Long? = null,
    @SerialName("received_at") val receivedAt: Long? = null,
    val status: String,
    val description: String,
    val location: String? = null,
    @SerialName("raw_status") val rawStatus: String? = null,
    @SerialName("sort_key") val sortKey: Long? = null,
    val fingerprint: String? = null,
)

data class BackupPreview(
    val version: Int,
    val appVersion: String,
    val exportedAtEpochMillis: Long,
    val shipmentCount: Int,
    val favoriteCount: Int,
    val details: List<ShipmentDetail>,
)

data class ExportPayload(
    val json: String,
    val fileName: String,
)

fun backupFileName(nowEpochMillis: Long = System.currentTimeMillis()): String {
    val day = Instant.ofEpochMilli(nowEpochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(fileDayFormatter)
    return "Pracely-Backup-$day.json"
}

fun buildPracelyBackup(
    details: List<ShipmentDetail>,
    appVersion: String,
    exportedAt: Long = System.currentTimeMillis(),
): ExportPayload {
    val payload = PracelyBackupFile(
        version = PRACELY_BACKUP_VERSION,
        exportedAt = exportedAt,
        appVersion = appVersion,
        shipments = details.map { detail ->
            val shipment = detail.shipment
            BackupShipment(
                trackingNumber = shipment.trackingNumber.value,
                courierId = shipment.courierId.value,
                title = shipment.title,
                merchantId = shipment.merchantId?.value,
                orderId = shipment.orderId,
                status = shipment.status.name,
                notes = shipment.notes,
                isFavorite = shipment.isFavorite,
                etaAt = shipment.etaEpochMillis,
                createdAt = shipment.createdAtEpochMillis,
                updatedAt = shipment.updatedAtEpochMillis,
                deliveredAt = shipment.deliveredAtEpochMillis,
                lastRefreshedAt = shipment.lastRefreshedAtEpochMillis,
                manualDelivered = shipment.manualDelivered,
                archivedAt = shipment.archivedAtEpochMillis,
                lastKnownLocation = shipment.lastKnownLocation,
                notificationEnabled = shipment.notificationEnabled,
                previousTrackingNumber = shipment.previousTrackingNumber?.value,
                successorTrackingNumber = shipment.successorTrackingNumber?.value,
                events = detail.events.map { event ->
                    BackupEvent(
                        eventTime = event.eventTimeEpochMillis,
                        receivedAt = event.receivedAtEpochMillis,
                        status = event.status.name,
                        description = event.description,
                        location = event.location,
                        rawStatus = event.rawStatus,
                        sortKey = event.sortKey,
                        fingerprint = event.fingerprint,
                    )
                },
            )
        },
    )
    return ExportPayload(
        json = backupJson.encodeToString(payload),
        fileName = backupFileName(exportedAt),
    )
}

/** @deprecated Use [buildPracelyBackup]; kept for any lingering call sites. */
fun buildTrackingHistoryExport(
    details: List<ShipmentDetail>,
    appVersion: String,
): String = buildPracelyBackup(details, appVersion).json

fun parsePracelyBackup(json: String): Result<BackupPreview> = runCatching {
    val trimmed = json.trim()
    require(trimmed.isNotEmpty()) { "Backup file is empty." }
    val file = backupJson.decodeFromString<PracelyBackupFile>(trimmed)
    require(file.version in 1..PRACELY_BACKUP_VERSION) {
        if (file.version > PRACELY_BACKUP_VERSION) {
            "This backup was made with a newer Pracely version."
        } else {
            "Unsupported backup version ${file.version}."
        }
    }
    require(file.shipments.isNotEmpty() || file.exportedAt > 0L) {
        "This doesn't look like a Pracely backup."
    }
    val details = file.shipments.mapIndexed { index, row ->
        row.toShipmentDetail(index)
    }
    BackupPreview(
        version = file.version,
        appVersion = file.appVersion,
        exportedAtEpochMillis = file.exportedAt,
        shipmentCount = details.size,
        favoriteCount = details.count { it.shipment.isFavorite },
        details = details,
    )
}

private fun BackupShipment.toShipmentDetail(index: Int): ShipmentDetail {
    val tracking = trackingNumber.trim()
    require(tracking.isNotEmpty()) { "Shipment ${index + 1} is missing a tracking number." }
    require(courierId.trim().isNotEmpty()) { "Shipment ${index + 1} is missing a courier." }
    val shipmentId = ShipmentId(UUID.randomUUID().toString())
    val status = runCatching { CanonicalStatus.valueOf(status) }
        .getOrDefault(CanonicalStatus.UNKNOWN)
    val now = System.currentTimeMillis()
    val shipment = Shipment(
        id = shipmentId,
        trackingNumber = TrackingNumber(tracking),
        courierId = CourierId(courierId.trim()),
        title = title?.trim()?.ifBlank { null },
        merchantId = merchantId?.trim()?.ifBlank { null }?.let(::MerchantId),
        orderId = orderId?.trim()?.ifBlank { null },
        successorTrackingNumber = successorTrackingNumber?.trim()?.ifBlank { null }
            ?.let(TrackingNumber::of),
        previousTrackingNumber = previousTrackingNumber?.trim()?.ifBlank { null }
            ?.let(TrackingNumber::of),
        status = status,
        etaEpochMillis = etaAt,
        isFavorite = isFavorite,
        notes = notes,
        lastRefreshedAtEpochMillis = lastRefreshedAt,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = createdAt,
        updatedAtEpochMillis = updatedAt,
        deliveredAtEpochMillis = deliveredAt,
        notificationEnabled = notificationEnabled,
        manualDelivered = manualDelivered,
        archivedAtEpochMillis = archivedAt,
        lastKnownLocation = lastKnownLocation,
    )
    val mappedEvents = events.mapIndexed { eventIndex, event ->
        val eventStatus = runCatching { CanonicalStatus.valueOf(event.status) }
            .getOrDefault(CanonicalStatus.UNKNOWN)
        val fingerprint = event.fingerprint?.takeIf { it.isNotBlank() }
            ?: "backup|$tracking|$eventIndex|${event.description.take(64)}"
        TrackingEvent(
            id = UUID.randomUUID().toString(),
            shipmentId = shipmentId,
            eventTimeEpochMillis = event.eventTime,
            receivedAtEpochMillis = event.receivedAt ?: now,
            status = eventStatus,
            rawStatus = event.rawStatus,
            description = event.description.ifBlank { eventStatus.name },
            location = event.location,
            sortKey = event.sortKey ?: eventIndex.toLong(),
            fingerprint = fingerprint,
        )
    }
    return ShipmentDetail(shipment = shipment, events = mappedEvents)
}
