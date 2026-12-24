package com.pracely.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shipments",
    indices = [
        Index(value = ["tracking_number"]),
        Index(value = ["canonical_status"]),
        Index(value = ["is_favorite"]),
        Index(value = ["updated_at"]),
        Index(value = ["courier_id", "tracking_number"], unique = true),
    ],
)
data class ShipmentEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "tracking_number") val trackingNumber: String,
    @ColumnInfo(name = "courier_id") val courierId: String,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "merchant_id") val merchantId: String?,
    @ColumnInfo(name = "order_id") val orderId: String?,
    @ColumnInfo(name = "successor_tracking_number") val successorTrackingNumber: String?,
    @ColumnInfo(name = "previous_tracking_number") val previousTrackingNumber: String?,
    @ColumnInfo(name = "canonical_status") val canonicalStatus: String,
    @ColumnInfo(name = "eta_at") val etaAt: Long?,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "notes") val notes: String?,
    @ColumnInfo(name = "last_refreshed_at") val lastRefreshedAt: Long?,
    @ColumnInfo(name = "last_attempt_at") val lastAttemptAt: Long?,
    @ColumnInfo(name = "last_error_code") val lastErrorCode: String?,
    @ColumnInfo(name = "last_error_message") val lastErrorMessage: String?,
    @ColumnInfo(name = "content_fingerprint") val contentFingerprint: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "delivered_at") val deliveredAt: Long?,
    @ColumnInfo(name = "notification_enabled") val notificationEnabled: Boolean,
    @ColumnInfo(name = "manual_delivered") val manualDelivered: Boolean,
    @ColumnInfo(name = "archived_at") val archivedAt: Long? = null,
    @ColumnInfo(name = "last_known_location") val lastKnownLocation: String? = null,
)
