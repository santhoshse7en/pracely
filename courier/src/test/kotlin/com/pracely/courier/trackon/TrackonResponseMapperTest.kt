package com.pracely.courier.trackon

import com.pracely.courier.api.CourierParsing
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackonResponseMapperTest {

    private val mapper = TrackonResponseMapper()

    @Test
    fun delivered_readsTimelineOldestFirst() {
        val snapshot = success(fixture("delivered"))

        assertEquals(CanonicalStatus.DELIVERED, snapshot.status)
        assertEquals(
            listOf(
                CanonicalStatus.CREATED,
                CanonicalStatus.IN_TRANSIT,
                CanonicalStatus.OUT_FOR_DELIVERY,
                CanonicalStatus.DELIVERED,
            ),
            snapshot.events.map { it.status },
        )
        assertEquals("Delivered", snapshot.events.last().description)
        assertEquals("JAIPUR", snapshot.events.last().location)
        assertEquals(
            CourierParsing.parseTime("22 Dec 2026", "13:05"),
            snapshot.events.last().eventTimeEpochMillis,
        )
        assertNull(snapshot.etaEpochMillis)
    }

    @Test
    fun inTransit_readsDueDateAndDecodesText() {
        val snapshot = success(fixture("in_transit"))

        assertEquals(CanonicalStatus.IN_TRANSIT, snapshot.status)
        assertEquals(CourierParsing.parseTime("24 Dec 2026"), snapshot.etaEpochMillis)
        assertEquals("JAIPUR & AJMER", snapshot.events.last().location)
    }

    @Test
    fun twelveHourTimes_areRead() {
        val html = fixture("in_transit").replace("20 Dec 2026 18:40", "20 Dec 2026, 06:40 pm")
        assertEquals(
            CourierParsing.parseTime("20 Dec 2026", "18:40"),
            success(html).events.first().eventTimeEpochMillis,
        )
    }

    @Test
    fun unreadableDates_keepThePageOrderWithoutInventingATime() {
        val html = fixture("in_transit")
            .replace("20 Dec 2026 18:40", "yesterday")
        val events = success(html).events

        assertEquals(listOf("Booked", "In Transit"), events.map { it.description })
        assertNull(events.first().eventTimeEpochMillis)
        assertNotNull(events.last().eventTimeEpochMillis)
    }

    @Test
    fun unknownRollup_fallsBackToTheLatestScan() {
        val html = fixture("delivered").replace("data-status=\"Delivered\"", "data-status=\"\"")
        assertEquals(CanonicalStatus.DELIVERED, success(html).status)
    }

    @Test
    fun madeUpAndInvalidNumbers_areNotFound() {
        listOf("not_found", "invalid_number").forEach {
            assertTrue(it, failure(fixture(it)) is DomainError.NotFound)
        }
    }

    @Test
    fun unfamiliarPages_areParseErrorsNotNotFound() {
        val outage = fixture("not_found")
            .replace("No tracking information is available for this number yet.", "Service is down.")
        listOf("", "<html><body>Maintenance</body></html>", outage).forEach {
            assertTrue(failure(it) is DomainError.Parse)
        }
    }

    @Test
    fun anotherPackagesResult_isNeverUsed() {
        val html = fixture("delivered").replace("data-awb=\"100000000001\"", "data-awb=\"100000000002\"")
        assertTrue(failure(html) is DomainError.Parse)
    }

    @Test
    fun statusWords_mapToTheRightStatus() {
        mapOf(
            "Undelivered - Consignee Not Available" to CanonicalStatus.FAILED,
            "Not Delivered" to CanonicalStatus.FAILED,
            "RTO Initiated" to CanonicalStatus.RETURN_IN_PROGRESS,
            "RTO Delivered" to CanonicalStatus.RETURNED,
            "Received at JAIPUR" to CanonicalStatus.AT_HUB,
            "Dispatched to DELHI" to CanonicalStatus.IN_TRANSIT,
            "Something new" to CanonicalStatus.UNKNOWN,
            null to CanonicalStatus.UNKNOWN,
        ).forEach { (raw, expected) -> assertEquals(raw, expected, TrackonStatusMapper.map(raw)) }
    }

    private fun map(html: String): Outcome<TrackingSnapshot> =
        mapper.map(TrackingNumber("100000000001"), html, fetchedAt = 1L)

    private fun success(html: String) = (map(html) as Outcome.Success).value

    private fun failure(html: String) = (map(html) as Outcome.Failure).error

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackon/$name.html")).readText()
}
