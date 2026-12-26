package com.pracely.android.feature.shipmentdetail

import com.pracely.android.testing.sampleEvent
import com.pracely.android.testing.sampleShipment
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class PackageFactsTest {

    private val now = at(14, 12)

    @Test
    fun scanLines_nameEachDayOnce_newestFirst() {
        val lines = scanLines(
            newestFirst = listOf(scan(at(14, 9)), scan(at(14, 6)), scan(at(13, 20)), scan(at(10, 8)), scan(null)),
            now = now,
            zone = ZoneOffset.UTC,
        )

        assertEquals(listOf("Today", "Today", "Yesterday", "10 Nov", ""), lines.map { it.day })
        assertEquals(listOf(true, false, true, true, false), lines.map { it.startsDay })
    }

    @Test
    fun scanLines_onlyFailedStepsAreSetbacks() {
        val lines = scanLines(
            listOf(scan(now, CanonicalStatus.ATTEMPT_MISSED), scan(now, CanonicalStatus.AT_HUB)),
            now,
            ZoneOffset.UTC,
        )

        assertEquals(listOf(true, false), lines.map { it.isSetback })
    }

    @Test
    fun nextStop_isNotPromisedWhenTheJourneyIsOverOrStalled() {
        assertNull(nextStop(facts(sampleShipment("a", status = CanonicalStatus.DELIVERED))))
        assertNull(nextStop(facts(sampleShipment("a").copy(manualDelivered = true))))
        assertNull(nextStop(facts(sampleShipment("a", status = CanonicalStatus.ATTEMPT_MISSED))))
    }

    @Test
    fun nextStop_ofAPackageGoingBack_isTheSender() {
        val returning = facts(
            sampleShipment("a", status = CanonicalStatus.RETURN_IN_PROGRESS),
            listOf(scan(now, CanonicalStatus.RETURN_IN_PROGRESS)),
        )

        assertEquals("back to the sender", nextStop(returning))
    }

    @Test
    fun notices_aNewNumberComesFirst() {
        val replaced = sampleShipment("a", status = CanonicalStatus.REROUTED)
            .copy(successorTrackingNumber = TrackingNumber("10000000001"))

        assertEquals(PackageNotice.NEW_NUMBER, facts(replaced).notices().first())
    }

    @Test
    fun notices_aWebsiteOnlyCourierIsNotShownAsAFailure() {
        val shipment = sampleShipment("a").copy(
            lastErrorCode = ERROR_UNSUPPORTED,
            lastErrorMessage = "Opens on their website",
            lastAttemptAtEpochMillis = now,
        )

        assertEquals(listOf(PackageNotice.ONLY_ON_WEBSITE), facts(shipment, websiteOnly = true).notices())
    }

    @Test
    fun notices_anUnknownNumberIsNotShownAsAConnectionProblem() {
        val failed = sampleShipment("a").copy(lastErrorMessage = "No answer", lastAttemptAtEpochMillis = now)

        assertEquals(
            listOf(PackageNotice.NUMBER_NOT_FOUND),
            facts(failed.copy(lastErrorCode = ERROR_NOT_FOUND)).notices(),
        )
        assertEquals(listOf(PackageNotice.REFRESH_FAILED), facts(failed.copy(lastErrorCode = "network")).notices())
    }

    @Test
    fun numberNotFound_asksToCheckTheNumberOnlyIfItNeverWorked() {
        assertTrue(numberNotFoundMessage(updatedBefore = false).startsWith("Check that the number"))
        assertFalse(numberNotFoundMessage(updatedBefore = true).contains("Check"))
        assertTrue(
            numberNotFoundMessage(updatedBefore = false, dateFromMessage = true).contains("your delivery message"),
        )
    }

    @Test
    fun numberNotFound_ekartPointsToTheShopInsteadOfItsBlankPage() {
        val message = numberNotFoundMessage(updatedBefore = false, dateFromMessage = true, askTheShop = "Ekart")

        assertTrue(message.startsWith("Ekart isn't sharing updates for this number. Check the app you ordered from."))
        assertTrue(message.contains("your delivery message"))
    }

    @Test
    fun website_hasNothingOnlyForNumbersEkartCannotFind() {
        val ekart = sampleShipment("a").copy(courierId = CourierId.Ekart)

        assertTrue(facts(ekart.copy(lastErrorCode = ERROR_NOT_FOUND)).websiteHasNothing)
        assertFalse(facts(ekart.copy(lastErrorCode = "network")).websiteHasNothing)
        assertFalse(facts(ekart).websiteHasNothing)
        val other = sampleShipment("a").copy(courierId = CourierId.Delhivery, lastErrorCode = ERROR_NOT_FOUND)
        assertFalse(facts(other).websiteHasNothing)
    }

    @Test
    fun notices_aHealthyPackageHasNone() {
        assertEquals(emptyList<PackageNotice>(), facts(sampleShipment("a"), listOf(scan(now))).notices())
    }

    @Test
    fun markDelivered_isOfferedAtTheDoorOrWhenTheCourierDoesNotSayIt() {
        val hour = 60 * 60 * 1000L
        val fresh = sampleShipment("a").copy(lastRefreshedAtEpochMillis = now - hour)

        assertFalse(shouldOfferMarkDelivered(fresh, websiteOnly = false, now = now))
        val atTheDoor = fresh.copy(status = CanonicalStatus.OUT_FOR_DELIVERY)
        assertTrue(shouldOfferMarkDelivered(atTheDoor, websiteOnly = false, now = now))
        assertTrue(shouldOfferMarkDelivered(fresh, websiteOnly = true, now = now))
        assertTrue(
            shouldOfferMarkDelivered(
                fresh.copy(lastRefreshedAtEpochMillis = now - 49 * hour),
                websiteOnly = false,
                now = now,
            ),
        )
        assertFalse(
            shouldOfferMarkDelivered(fresh.copy(status = CanonicalStatus.DELIVERED), websiteOnly = true, now = now),
        )
    }

    private fun facts(
        shipment: Shipment,
        events: List<TrackingEvent> = emptyList(),
        websiteOnly: Boolean = false,
    ) = PackageFacts.of(
        detail = ShipmentDetail(shipment, events),
        uiState = DetailUiState(),
        courierName = "Delhivery",
        websiteUrl = null,
        websiteOnly = websiteOnly,
    )

    private fun scan(at: Long?, status: CanonicalStatus = CanonicalStatus.IN_TRANSIT) =
        sampleEvent("a", status = status, location = "Pune", at = at)

    private fun at(day: Int, hour: Int): Long =
        LocalDateTime.of(2023, 11, day, hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
}
