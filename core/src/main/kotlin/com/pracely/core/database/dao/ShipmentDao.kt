package com.pracely.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.database.entity.TrackingEventEntity
import kotlinx.coroutines.flow.Flow

/**
 * Shipment writes use targeted UPDATE queries instead of full-row replace on purpose:
 * 1. `INSERT OR REPLACE` deletes the conflicting row first, which fires the
 *    `ON DELETE CASCADE` on tracking_events and would wipe the timeline on every refresh.
 * 2. Full-row writes from a stale in-memory copy silently revert concurrent edits
 *    (e.g. a favorite toggled while a refresh is in flight).
 */
@Dao
@Suppress("TooManyFunctions") // Targeted per-field updates are the point (see class KDoc).
interface ShipmentDao {
    @Query(
        """
        SELECT * FROM shipments
        WHERE (
              :filter = 'ALL'
           OR (:filter = 'FAVORITES' AND is_favorite = 1 AND archived_at IS NULL)
           OR (:filter = 'ACTIVE' AND archived_at IS NULL
               AND canonical_status NOT IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
               AND manual_delivered = 0)
           OR (:filter = 'COMPLETED' AND archived_at IS NULL
               AND (canonical_status IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
                    OR manual_delivered = 1))
           OR (:filter = 'ARCHIVED' AND archived_at IS NOT NULL)
        )
        ORDER BY updated_at DESC
        """,
    )
    fun pagingSource(filter: String): PagingSource<Int, ShipmentEntity>

    @Query("SELECT * FROM shipments WHERE id = :id")
    fun observeById(id: String): Flow<ShipmentEntity?>

    @Query("SELECT * FROM shipments WHERE id = :id")
    suspend fun getById(id: String): ShipmentEntity?

    /** Ignores case: versions before 2.0.0 saved numbers the way they were typed. */
    @Query(
        """
        SELECT * FROM shipments
        WHERE tracking_number = :trackingNumber COLLATE NOCASE
          AND (:courierId IS NULL OR courier_id = :courierId)
        LIMIT 1
        """,
    )
    suspend fun findByTracking(trackingNumber: String, courierId: String?): ShipmentEntity?

    /** Returns -1 when the unique (courier_id, tracking_number) index rejects a duplicate. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ShipmentEntity): Long

    @Query("UPDATE shipments SET is_favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean): Int

    /** The date from a delivery message, only while the courier itself has said nothing. */
    @Query("UPDATE shipments SET eta_at = :etaAt WHERE id = :id AND canonical_status = 'UNKNOWN'")
    suspend fun setPromisedArrival(id: String, etaAt: Long): Int

    @Query("UPDATE shipments SET notes = :notes WHERE id = :id")
    suspend fun setNotes(id: String, notes: String?): Int

    @Query("UPDATE shipments SET title = :title WHERE id = :id")
    suspend fun setTitle(id: String, title: String?): Int

    @Query("UPDATE shipments SET notification_enabled = :enabled WHERE id = :id")
    suspend fun setNotificationEnabled(id: String, enabled: Boolean): Int

    @Query(
        """
        UPDATE shipments SET
            manual_delivered = 1,
            canonical_status = 'DELIVERED',
            delivered_at = COALESCE(delivered_at, :now),
            updated_at = :now
        WHERE id = :id
        """,
    )
    suspend fun markDeliveredLocally(id: String, now: Long): Int

    /** Only touches a package the user marked; a courier's own "delivered" stays. */
    @Query(
        """
        UPDATE shipments SET
            manual_delivered = 0,
            canonical_status = :status,
            delivered_at = :deliveredAt,
            updated_at = :updatedAt
        WHERE id = :id AND manual_delivered = 1
        """,
    )
    suspend fun unmarkDelivered(id: String, status: String, deliveredAt: Long?, updatedAt: Long): Int

    @Query(
        """
        UPDATE shipments SET
            canonical_status = :status,
            eta_at = :etaAt,
            last_refreshed_at = :fetchedAt,
            last_attempt_at = :fetchedAt,
            last_error_code = NULL,
            last_error_message = NULL,
            content_fingerprint = :fingerprint,
            updated_at = :updatedAt,
            delivered_at = :deliveredAt,
            successor_tracking_number = :successorTrackingNumber,
            last_known_location = COALESCE(:lastKnownLocation, last_known_location)
        WHERE id = :id
        """,
    )
    @Suppress("LongParameterList") // Mirrors the refresh-owned column set 1:1.
    suspend fun applyRefreshSuccess(
        id: String,
        status: String,
        etaAt: Long?,
        fetchedAt: Long,
        fingerprint: String,
        updatedAt: Long,
        deliveredAt: Long?,
        successorTrackingNumber: String?,
        lastKnownLocation: String?,
    ): Int

    @Query(
        """
        UPDATE shipments SET
            tracking_number = :newTrackingNumber,
            previous_tracking_number = :previousTrackingNumber,
            successor_tracking_number = NULL,
            content_fingerprint = NULL,
            updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun adoptTrackingNumber(
        id: String,
        newTrackingNumber: String,
        previousTrackingNumber: String,
        updatedAt: Long,
    ): Int

    /**
     * Same number, different courier: everything the old courier told us is dropped so the
     * next refresh starts clean. A user's own "delivered" mark is kept.
     */
    @Query(
        """
        UPDATE shipments SET
            courier_id = :courierId,
            canonical_status = CASE WHEN manual_delivered = 1 THEN canonical_status ELSE 'UNKNOWN' END,
            delivered_at = CASE WHEN manual_delivered = 1 THEN delivered_at ELSE NULL END,
            eta_at = NULL,
            successor_tracking_number = NULL,
            previous_tracking_number = NULL,
            last_refreshed_at = NULL,
            last_attempt_at = NULL,
            last_error_code = NULL,
            last_error_message = NULL,
            content_fingerprint = NULL,
            last_known_location = NULL,
            updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun changeCourier(id: String, courierId: String, updatedAt: Long): Int

    @Query(
        """
        SELECT * FROM shipments
        WHERE courier_id = :courierId
          AND successor_tracking_number = :successor COLLATE NOCASE
        LIMIT 1
        """,
    )
    suspend fun findBySuccessor(courierId: String, successor: String): ShipmentEntity?

    @Query(
        """
        SELECT * FROM shipments
        WHERE courier_id = :courierId
          AND previous_tracking_number = :previous COLLATE NOCASE
        LIMIT 1
        """,
    )
    suspend fun findByPrevious(courierId: String, previous: String): ShipmentEntity?

    /** Content unchanged: record freshness without bumping updated_at (keeps list order stable). */
    @Query(
        """
        UPDATE shipments SET
            last_refreshed_at = :fetchedAt,
            last_attempt_at = :fetchedAt,
            last_error_code = NULL,
            last_error_message = NULL
        WHERE id = :id
        """,
    )
    suspend fun applyRefreshFreshness(id: String, fetchedAt: Long): Int

    /** Errors record the attempt but never bump updated_at — a failed refresh must not reorder the list. */
    @Query(
        """
        UPDATE shipments SET
            last_attempt_at = :attemptAt,
            last_error_code = :code,
            last_error_message = :message
        WHERE id = :id
        """,
    )
    suspend fun applyRefreshError(id: String, attemptAt: Long, code: String, message: String): Int

    @Query("DELETE FROM shipments WHERE id = :id")
    suspend fun delete(id: String)

    /**
     * Permanently remove completed deliveries older than [cutoffEpochMillis].
     * Uses delivered_at when present, otherwise updated_at.
     * Favorites and archived shipments were kept on purpose, so they are never removed.
     */
    @Query(
        """
        DELETE FROM shipments
        WHERE (canonical_status IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
               OR manual_delivered = 1)
          AND is_favorite = 0
          AND archived_at IS NULL
          AND COALESCE(delivered_at, updated_at) < :cutoffEpochMillis
        """,
    )
    suspend fun deleteCompletedOlderThan(cutoffEpochMillis: Long): Int

    @Query("DELETE FROM shipments")
    suspend fun clearAll()

    @Query(
        """
        SELECT id FROM shipments
        WHERE archived_at IS NULL
          AND canonical_status NOT IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
          AND manual_delivered = 0
        """,
    )
    suspend fun activeShipmentIds(): List<String>

    @Query("UPDATE shipments SET archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun setArchivedAt(id: String, archivedAt: Long?, updatedAt: Long): Int

    @Query("SELECT * FROM shipments ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<ShipmentEntity>>

    @Query("SELECT * FROM shipments")
    suspend fun listAll(): List<ShipmentEntity>

    @Query("SELECT MAX(last_refreshed_at) FROM shipments")
    fun observeMaxLastRefreshedAt(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM shipments WHERE archived_at IS NOT NULL")
    fun observeArchivedCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM shipments
        WHERE archived_at IS NULL
          AND canonical_status NOT IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
          AND manual_delivered = 0
        """,
    )
    fun observeActiveCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM shipments
        WHERE archived_at IS NULL
          AND (canonical_status IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
               OR manual_delivered = 1)
        """,
    )
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM shipments WHERE is_favorite = 1 AND archived_at IS NULL")
    fun observeFavoriteCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM shipments
        WHERE archived_at IS NULL
          AND canonical_status NOT IN ('DELIVERED', 'RETURNED', 'LOST', 'CANCELLED')
          AND manual_delivered = 0
          AND eta_at BETWEEN :dayStart AND :dayEnd
        """,
    )
    fun observeArrivingBetween(dayStart: Long, dayEnd: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM shipments
        WHERE archived_at IS NULL
          AND manual_delivered = 0
          AND canonical_status = 'RETURN_IN_PROGRESS'
        """,
    )
    fun observeReturningCount(): Flow<Int>

    @Query(
        """
        SELECT merchant_id AS merchantId, COUNT(*) AS count FROM shipments
        WHERE merchant_id IS NOT NULL AND archived_at IS NULL
        GROUP BY merchant_id
        """,
    )
    fun observeMerchantCounts(): Flow<List<MerchantCountRow>>
}

data class MerchantCountRow(
    val merchantId: String,
    val count: Int,
)

@Dao
interface TrackingEventDao {
    /** Timestamped events in chronological order; undated events sink to the end by insertion order. */
    @Query(
        """
        SELECT * FROM tracking_events
        WHERE shipment_id = :shipmentId
        ORDER BY (event_time IS NULL) ASC, event_time ASC, sort_key ASC
        """,
    )
    fun observeForShipment(shipmentId: String): Flow<List<TrackingEventEntity>>

    @Query(
        """
        SELECT * FROM tracking_events
        WHERE shipment_id = :shipmentId
        ORDER BY (event_time IS NULL) ASC, event_time ASC, sort_key ASC
        """,
    )
    suspend fun forShipment(shipmentId: String): List<TrackingEventEntity>

    /** IGNORE + unique (shipment_id, fingerprint) index makes re-inserting known events a no-op. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<TrackingEventEntity>)

    /** Wipe timeline before inserting a replacement journey (AWB handoff / scoped rescrape). */
    @Query("DELETE FROM tracking_events WHERE shipment_id = :shipmentId")
    suspend fun deleteForShipment(shipmentId: String)
}
