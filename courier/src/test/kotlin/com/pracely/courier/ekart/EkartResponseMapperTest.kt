package com.pracely.courier.ekart

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EkartResponseMapperTest {
    private val mapper = EkartResponseMapper()

    @Test
    fun inTransitFixture_mapsScansStatusAndArrivalDate() {
        val snapshot = success("FMPC0000000001", fixture("success_in_transit.json"))
        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.status)
        assertEquals(
            listOf(
                CanonicalStatus.CREATED,
                CanonicalStatus.PICKED_UP,
                CanonicalStatus.AT_HUB,
                CanonicalStatus.IN_TRANSIT,
            ),
            snapshot.events.map { it.status },
        )
        assertEquals(1_784_466_600_000L, snapshot.events.first().eventTimeEpochMillis)
        assertEquals("MUMBAI", snapshot.events.first().location)
        assertEquals(1_784_917_799_000L, snapshot.etaEpochMillis)
    }

    @Test
    fun scanTimesOutOfOrder_statusComesFromEkartsLastScan() {
        // Ekart can stamp a scan earlier than the one before it. Its own page keeps the list order.
        val body = shipment(
            """{"date": 1784522700000, "statusDetails": "Pickup From Seller"}""",
            """{"date": 1784466660000, "statusDetails": "Dispatched to MotherHub BLR"}""",
        )
        assertEquals(CanonicalStatus.IN_TRANSIT, success("FMPC0000000001", body).status)
    }

    @Test
    fun unknownLastScan_keepsTheLastKnownStatus() {
        val body = shipment(
            """{"date": 1784254440000, "statusDetails": "Out For Delivery"}""",
            """{"date": 1784275140000, "statusDetails": "Some future scan"}""",
        )
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, success("FMPC0000000001", body).status)
    }

    @Test
    fun replyWithoutTheTrackingNumber_isAFormatErrorNotAMissingPackage() {
        val replies = listOf(
            """{"csrfError":{"message":"invalid csrf token","code":"EBADCSRFTOKEN"}}""",
            """{"FMPC0000000001":{"trackingEvents":[]}}""",
        )
        replies.forEach { body ->
            val outcome = mapper.map(TrackingNumber("FMPC0000000001"), body, 1_000L)
            assertTrue(body, (outcome as Outcome.Failure).error is DomainError.Parse)
        }
    }

    @Test
    fun deliveredFixture_mapsTerminalStatus() {
        val outcome = mapper.map(TrackingNumber("SRTP0000000001"), fixture("success_delivered.json"), 1_000L)
        val snapshot = (outcome as Outcome.Success).value
        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(CanonicalStatus.DELIVERED, snapshot.events.last().status)
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, snapshot.events[1].status)
    }

    @Test
    fun notFoundFixture_returnsFailure() {
        val outcome = mapper.map(TrackingNumber("FMPC0000000000"), fixture("not_found.json"), 1_000L)
        val error = (outcome as Outcome.Failure).error
        assertTrue(error is DomainError.NotFound)
    }

    @Test
    fun htmlBody_returnsParseFailure() {
        // Ekart serves its SPA shell when the session bootstrap fails; the mapper
        // must not try to parse HTML as tracking data.
        val outcome = mapper.map(
            TrackingNumber("FMPC0000000001"),
            "<!DOCTYPE><html><head><title>EKL</title></head></html>",
            1_000L,
        )
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    @Test
    fun malformedJson_returnsParseFailure() {
        val outcome = mapper.map(TrackingNumber("FMPC0000000001"), "not json {", 1_000L)
        assertTrue((outcome as Outcome.Failure).error is DomainError.Parse)
    }

    @Test
    fun fingerprint_isStableAcrossIdenticalPayloads() {
        val a = mapper.map(TrackingNumber("FMPC0000000001"), fixture("success_in_transit.json"), 1_000L)
        val b = mapper.map(TrackingNumber("FMPC0000000001"), fixture("success_in_transit.json"), 2_000L)
        assertEquals(
            (a as Outcome.Success).value.contentFingerprint,
            (b as Outcome.Success).value.contentFingerprint,
        )
    }

    private fun success(number: String, body: String) =
        (mapper.map(TrackingNumber(number), body, 1_000L) as Outcome.Success).value

    private fun shipment(vararg scans: String) =
        """{"FMPC0000000001": {"shipmentTrackingDetails": [${scans.joinToString()}]}}"""

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("ekart/$name")) {
            "Missing fixture ekart/$name"
        }.bufferedReader().use { it.readText() }
}

class EkartStatusMapperTest {

    @Test
    fun rollupStatuses_mapToCanonical() {
        assertEquals(CanonicalStatus.IN_TRANSIT, EkartStatusMapper.map("IN_TRANSIT"))
        assertEquals(CanonicalStatus.DELIVERED, EkartStatusMapper.map("DELIVERED"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, EkartStatusMapper.map("OUT_FOR_DELIVERY"))
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, EkartStatusMapper.map("RTO_INITIATED"))
    }

    @Test
    fun scanTexts_mapToCanonical() {
        assertEquals(CanonicalStatus.CREATED, EkartStatusMapper.map("Shipment Created"))
        assertEquals(CanonicalStatus.CREATED, EkartStatusMapper.map("Out For Pickup"))
        assertEquals(CanonicalStatus.PICKED_UP, EkartStatusMapper.map("Pick Up From Seller"))
        assertEquals(CanonicalStatus.PICKED_UP, EkartStatusMapper.map("Pickup From Seller"))
        assertEquals(CanonicalStatus.AT_HUB, EkartStatusMapper.map("Received at MotherHub BLR"))
        assertEquals(CanonicalStatus.IN_TRANSIT, EkartStatusMapper.map("Dispatched to MotherHub DEL"))
        assertEquals(CanonicalStatus.OUT_FOR_DELIVERY, EkartStatusMapper.map("Out For Delivery"))
        assertEquals(
            CanonicalStatus.FAILED,
            EkartStatusMapper.map("Unsuccessful Delivery Attempt (No response from customer)"),
        )
        assertEquals(CanonicalStatus.RETURN_IN_PROGRESS, EkartStatusMapper.map("Marked RTO: ORDER_REJECT"))
        assertEquals(CanonicalStatus.RETURNED, EkartStatusMapper.map("RTO Delivered"))
        assertEquals(CanonicalStatus.CANCELLED, EkartStatusMapper.map("Order Cancelled"))
    }

    @Test
    fun blankAndUnknown_mapToUnknown() {
        assertEquals(CanonicalStatus.UNKNOWN, EkartStatusMapper.map(null))
        assertEquals(CanonicalStatus.UNKNOWN, EkartStatusMapper.map(""))
        assertEquals(CanonicalStatus.UNKNOWN, EkartStatusMapper.map("Gibberish status"))
    }
}
