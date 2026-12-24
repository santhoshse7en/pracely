package com.pracely.android.feature.settings

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PracelyBackupTest {

    @Test
    fun exportRoundTrip_preservesShipmentsAndVersion() {
        val details = listOf(
            ShipmentDetail(
                shipment = sampleShipment(favorite = true),
                events = listOf(
                    TrackingEvent(
                        id = "e1",
                        shipmentId = ShipmentId("s1"),
                        eventTimeEpochMillis = 1_700_000_000_000L,
                        receivedAtEpochMillis = 1_700_000_000_100L,
                        status = CanonicalStatus.IN_TRANSIT,
                        rawStatus = "In Transit",
                        description = "Arrived at hub",
                        location = "Chennai",
                        sortKey = 0,
                        fingerprint = "fp1",
                    ),
                ),
            ),
        )
        val payload = buildPracelyBackup(details, appVersion = "1.0.0", exportedAt = 1_721_800_000_000L)
        assertTrue(payload.fileName.startsWith("Pracely-Backup-"))
        assertTrue(payload.fileName.endsWith(".json"))
        assertTrue(payload.json.contains("\"version\": 1"))

        val preview = parsePracelyBackup(payload.json).getOrThrow()
        assertEquals(1, preview.version)
        assertEquals("1.0.0", preview.appVersion)
        assertEquals(1, preview.shipmentCount)
        assertEquals(1, preview.favoriteCount)
        assertEquals("123456789012", preview.details.single().shipment.trackingNumber.value)
        assertEquals("Chennai", preview.details.single().events.single().location)
    }

    @Test
    fun parse_rejectsEmptyFile() {
        assertTrue(parsePracelyBackup("").isFailure)
    }

    @Test
    fun parse_acceptsLegacyShapeWithoutNewFields() {
        val legacy = """
            {
              "exported_at": 1721800000000,
              "app_version": "0.9.0",
              "shipments": [
                {
                  "tracking_number": "ABC123",
                  "courier_id": "delhivery",
                  "status": "DELIVERED",
                  "created_at": 1,
                  "updated_at": 2,
                  "events": []
                }
              ]
            }
        """.trimIndent()
        val preview = parsePracelyBackup(legacy).getOrThrow()
        assertEquals(1, preview.version)
        assertEquals(1, preview.shipmentCount)
        assertEquals(0, preview.favoriteCount)
    }

    private fun sampleShipment(favorite: Boolean) = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId("delhivery"),
        title = "Amazon Package",
        merchantId = null,
        orderId = null,
        successorTrackingNumber = null,
        previousTrackingNumber = null,
        status = CanonicalStatus.IN_TRANSIT,
        etaEpochMillis = null,
        isFavorite = favorite,
        notes = null,
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 2L,
        deliveredAtEpochMillis = null,
        notificationEnabled = true,
        manualDelivered = false,
        archivedAtEpochMillis = null,
        lastKnownLocation = "Chennai",
    )
}
