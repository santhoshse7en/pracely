package com.pracely.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pracely.core.database.dao.ShipmentDao
import com.pracely.core.database.dao.TrackingEventDao
import com.pracely.core.database.entity.ShipmentEntity
import com.pracely.core.database.entity.TrackingEventEntity

@Database(
    entities = [
        ShipmentEntity::class,
        TrackingEventEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class PracelyDatabase : RoomDatabase() {
    abstract fun shipmentDao(): ShipmentDao

    abstract fun trackingEventDao(): TrackingEventDao

    companion object {
        /** v2: Order Inbox — merchant identity and merchant order number per shipment. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shipments ADD COLUMN merchant_id TEXT")
                db.execSQL("ALTER TABLE shipments ADD COLUMN order_id TEXT")
            }
        }

        /** v3: Courier AWB redirects — successor/previous waybills on one shipment. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shipments ADD COLUMN successor_tracking_number TEXT")
                db.execSQL("ALTER TABLE shipments ADD COLUMN previous_tracking_number TEXT")
            }
        }

        /** v4: Soft archive — hide finished packages without deleting history. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shipments ADD COLUMN archived_at INTEGER")
            }
        }

        /** v5: Last known hub/city for living package motion lines. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shipments ADD COLUMN last_known_location TEXT")
            }
        }

        /** Every migration a release build needs; add new ones here. */
        val ALL_MIGRATIONS = listOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
    }
}
