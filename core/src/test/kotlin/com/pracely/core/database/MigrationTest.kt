package com.pracely.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Builds each old database from its exported schema, then opens it the way a release build
 * does. Room checks the migrated tables against the current entities and throws on a mismatch.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun everyPastVersion_upgradesAndKeepsShipmentsAndTimeline() {
        val latest = schemaVersions().max()
        val pastVersions = schemaVersions().filter { it < latest }
        assertTrue(pastVersions.isNotEmpty())

        pastVersions.forEach { version ->
            createDatabase(version)

            val db = openAsReleaseBuild()
            try {
                runBlocking {
                    val shipment = db.shipmentDao().listAll().single()
                    assertEquals("from v$version", "123456789012", shipment.trackingNumber)
                    assertEquals("from v$version", "Birthday gift", shipment.title)
                    assertTrue("from v$version", shipment.isFavorite)
                    val event = db.trackingEventDao().forShipment(shipment.id).single()
                    assertEquals("from v$version", "Arrived at hub", event.description)
                }
                assertEquals(latest, db.openHelper.readableDatabase.version)
            } finally {
                db.close()
                context.deleteDatabase(DB_NAME)
            }
        }
    }

    private fun openAsReleaseBuild() =
        Room.databaseBuilder(context, PracelyDatabase::class.java, DB_NAME)
            .apply { PracelyDatabase.ALL_MIGRATIONS.forEach { addMigrations(it) } }
            .allowMainThreadQueries()
            .build()

    private fun createDatabase(version: Int) {
        val file = context.getDatabasePath(DB_NAME).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val schema = schema(version)
            schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { entity ->
                val table = entity.text("tableName")
                val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
                (listOf(entity) + indices).forEach {
                    db.execSQL(it.text("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            // Only columns that have existed since v1.
            db.execSQL(
                "INSERT INTO shipments (id, tracking_number, courier_id, title, canonical_status, " +
                    "is_favorite, created_at, updated_at, notification_enabled, manual_delivered) " +
                    "VALUES ('s1', '123456789012', 'delhivery', 'Birthday gift', 'IN_TRANSIT', 1, 1, 2, 1, 0)",
            )
            db.execSQL(
                "INSERT INTO tracking_events (id, shipment_id, received_at, canonical_status, " +
                    "description, sort_key, fingerprint) " +
                    "VALUES ('e1', 's1', 1, 'AT_HUB', 'Arrived at hub', 0, 'fp')",
            )
            db.version = version
        }
    }

    private fun schema(version: Int): JsonObject =
        Json.parseToJsonElement(File(SCHEMA_DIR, "$version.json").readText())
            .jsonObject.getValue("database").jsonObject

    private fun schemaVersions(): List<Int> =
        File(SCHEMA_DIR).listFiles().orEmpty().map { it.nameWithoutExtension.toInt() }.sorted()

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    private companion object {
        const val DB_NAME = "migration-test.db"
        const val SCHEMA_DIR = "schemas/com.pracely.core.database.PracelyDatabase"
    }
}
