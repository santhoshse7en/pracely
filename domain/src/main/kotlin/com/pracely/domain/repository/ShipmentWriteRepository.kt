package com.pracely.domain.repository

import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.Outcome

/**
 * Local-first writes (notes, favorites, add/delete). Refresh is separate.
 */
@Suppress("TooManyFunctions") // Write surface mirrors every user-owned mutation.
interface ShipmentWriteRepository {
    /**
     * [promisedArrivalEpochMillis] is the arrival a pasted delivery message states. A package already
     * tracked takes it too, unless its courier has given a status: then the courier knows better.
     */
    @Suppress("LongParameterList") // Everything one delivery message can say about a package.
    suspend fun addShipment(
        trackingNumber: TrackingNumber,
        courierId: CourierId,
        title: String? = null,
        merchantId: MerchantId? = null,
        orderId: String? = null,
        promisedArrivalEpochMillis: Long? = null,
    ): Outcome<ShipmentId>

    suspend fun updateNotes(id: ShipmentId, notes: String?): Outcome<Unit>

    /** User-facing package name ("Laptop Stand"); null clears back to the tracking number. */
    suspend fun updateTitle(id: ShipmentId, title: String?): Outcome<Unit>

    /**
     * Adopt a courier-issued replacement AWB onto this shipment (same card,
     * new tracking number). Merges away any duplicate that was accidentally
     * added for the successor waybill.
     */
    suspend fun adoptSuccessorTracking(id: ShipmentId): Outcome<TrackingNumber>

    /**
     * Track the same number with a different courier. Clears the old courier's status and
     * timeline; name, notes and favorite stay. Fails if that courier + number is already saved.
     */
    suspend fun changeCourier(id: ShipmentId, courierId: CourierId): Outcome<Unit>

    suspend fun setFavorite(id: ShipmentId, favorite: Boolean): Outcome<Unit>

    suspend fun setNotificationEnabled(id: ShipmentId, enabled: Boolean): Outcome<Unit>

    suspend fun markDeliveredLocally(id: ShipmentId): Outcome<Unit>

    /**
     * Takes back [markDeliveredLocally]. Undo passes the shipment as it was [before]; without it
     * the status comes from the courier's latest scan, or is unknown until the next refresh.
     */
    suspend fun unmarkDelivered(id: ShipmentId, before: Shipment? = null): Outcome<Unit>

    suspend fun archiveShipment(id: ShipmentId): Outcome<Unit>

    /** Undo passes the shipment as it was [before] archiving, so it returns to its old place in the list. */
    suspend fun unarchiveShipment(id: ShipmentId, before: Shipment? = null): Outcome<Unit>

    suspend fun deleteShipment(id: ShipmentId): Outcome<Unit>

    /**
     * Permanently delete completed deliveries older than [cutoffEpochMillis],
     * keeping favorites and archived shipments.
     * Returns how many rows were removed.
     */
    suspend fun deleteCompletedOlderThan(cutoffEpochMillis: Long): Outcome<Int>

    suspend fun clearAll(): Outcome<Unit>

    /**
     * Import shipments from a local backup. Skips rows that already exist for the
     * same courier + tracking number. Events are restored for newly imported rows.
     */
    suspend fun importShipmentDetails(details: List<ShipmentDetail>): Outcome<ImportBackupResult>

    companion object {
        const val MAX_NOTES_LENGTH = 2_000
    }
}

data class ImportBackupResult(
    val imported: Int,
    val skippedDuplicates: Int,
)
