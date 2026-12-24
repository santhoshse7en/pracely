package com.pracely.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracking_events",
    foreignKeys = [
        ForeignKey(
            entity = ShipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["shipment_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["shipment_id"]),
        Index(value = ["shipment_id", "fingerprint"], unique = true),
    ],
)
data class TrackingEventEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "shipment_id") val shipmentId: String,
    @ColumnInfo(name = "event_time") val eventTime: Long?,
    @ColumnInfo(name = "received_at") val receivedAt: Long,
    @ColumnInfo(name = "canonical_status") val canonicalStatus: String,
    @ColumnInfo(name = "raw_status") val rawStatus: String?,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "location") val location: String?,
    @ColumnInfo(name = "sort_key") val sortKey: Long,
    @ColumnInfo(name = "fingerprint") val fingerprint: String,
)
