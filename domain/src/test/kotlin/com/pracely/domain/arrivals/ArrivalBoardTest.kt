package com.pracely.domain.arrivals

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class ArrivalBoardTest {

    private val zone = ZoneOffset.UTC

    // Tuesday 14 November 2023, 12:00 UTC.
    private val now = at(14, 12)
    private val systemLocale = Locale.getDefault()

    // Some locales write "pm".
    @Before
    fun fixLocale() = Locale.setDefault(Locale.US)

    @After
    fun restoreLocale() = Locale.setDefault(systemLocale)

    @Test
    fun build_ordersSectionsByWhatMattersMost() {
        val sections = board(
            parcel("later", eta = at(20)),
            parcel("undated"),
            parcel("back", CanonicalStatus.RETURN_IN_PROGRESS, at(15)),
            parcel("tomorrow", eta = at(15, 18)),
            parcel("late", eta = at(12)),
            parcel("today", eta = at(14, 21)),
            parcel("out", CanonicalStatus.OUT_FOR_DELIVERY),
        )

        assertEquals(
            listOf(
                ArrivalGroup.OUT_FOR_DELIVERY to listOf("out"),
                ArrivalGroup.NEEDS_ATTENTION to listOf("late"),
                ArrivalGroup.TODAY to listOf("today"),
                ArrivalGroup.TOMORROW to listOf("tomorrow"),
                ArrivalGroup.LATER to listOf("later"),
                ArrivalGroup.NO_DATE to listOf("undated"),
                ArrivalGroup.GOING_BACK to listOf("back"),
            ),
            sections.map { section -> section.group to section.shipments.map { it.id.value } },
        )
    }

    @Test
    fun build_leavesOutPackagesThatAreNoLongerComing() {
        val sections = board(
            parcel("delivered", CanonicalStatus.DELIVERED),
            parcel("lost", CanonicalStatus.LOST),
            parcel("marked").copy(manualDelivered = true),
            parcel("archived").copy(archivedAtEpochMillis = now),
        )

        assertEquals(emptyList<ArrivalSection>(), sections)
    }

    @Test
    fun build_putsTheSoonestFirstWithinASection() {
        val sections = board(parcel("b", eta = at(20)), parcel("a", eta = at(18)))

        assertEquals(listOf("a", "b"), sections.single().shipments.map { it.id.value })
    }

    @Test
    fun groupOf_aMissedDelivery_needsAttentionEvenWithADateAhead() {
        assertEquals(
            ArrivalGroup.NEEDS_ATTENTION,
            ArrivalBoard.groupOf(CanonicalStatus.ATTEMPT_MISSED, at(16), now, zone),
        )
    }

    @Test
    fun date_isATimeOnlyWhenTheCourierGaveOne() {
        assertEquals(ArrivalDate("by", "6 PM"), date(at(15, 18)))
        assertEquals(ArrivalDate(null, "Today"), date(at(14)))
        assertEquals(ArrivalDate("Wed", "15"), date(at(15)))
        assertEquals(ArrivalDate("Mon", "20"), date(at(20, 18)))
        assertEquals(ArrivalDate("Nov", "28"), date(at(28)))
        assertNull(date(null))
    }

    @Test
    fun date_ofAPackageOutForDelivery_doesNotHideThatItIsTomorrow() {
        val date = ArrivalBoardCopy.date(CanonicalStatus.OUT_FOR_DELIVERY, at(15, 18), now, zone)

        assertEquals(ArrivalDate("Wed", "15"), date)
    }

    @Test
    fun date_outsideADaySection_namesTheDayWithTheTime() {
        fun date(day: Int) =
            ArrivalBoardCopy.date(CanonicalStatus.IN_TRANSIT, at(day, 18), now, zone, underDay = false)

        assertEquals(ArrivalDate("Today", "6 PM"), date(14))
        assertEquals(ArrivalDate("Tomorrow", "6 PM"), date(15))
        assertEquals(ArrivalDate("Mon", "20"), date(20))
    }

    @Test
    fun pastDate_isTheDayItArrived() {
        assertEquals(ArrivalDate("Nov", "9"), ArrivalBoardCopy.pastDate(at(9, 14), zone))
    }

    @Test
    fun justArrived_isTheLastWeekNewestFirst() {
        fun arrived(id: String, day: Int) =
            parcel(id, CanonicalStatus.DELIVERED).copy(deliveredAtEpochMillis = at(day))

        val shown = ArrivalBoard.justArrived(
            listOf(
                arrived("old", 2),
                arrived("a", 9),
                arrived("d", 13),
                arrived("b", 11),
                arrived("c", 12),
                arrived("archived", 13).copy(archivedAtEpochMillis = now),
                parcel("moving"),
            ),
            now,
        )

        assertEquals(listOf("d", "c", "b"), shown.map { it.id.value })
    }

    @Test
    fun justArrived_includesPackagesMarkedDeliveredByHand() {
        val marked = parcel("a").copy(manualDelivered = true, deliveredAtEpochMillis = at(13))

        assertEquals(listOf(marked), ArrivalBoard.justArrived(listOf(marked), now))
    }

    @Test
    fun headline_saysTheDay() {
        assertEquals(BoardHeadline("Tomorrow", "By 6 PM"), headline(CanonicalStatus.AT_HUB, at(15, 18)))
        assertEquals(BoardHeadline("Today", "By 9 PM"), headline(CanonicalStatus.OUT_FOR_DELIVERY, at(14, 21)))
        assertEquals(BoardHeadline("Mon, 20 Nov", null), headline(CanonicalStatus.IN_TRANSIT, at(20)))
    }

    @Test
    fun headline_withoutADate_saysWhatIsHappening() {
        assertEquals(BoardHeadline("Reached Pune", null), headline(CanonicalStatus.AT_HUB, null))
        assertEquals(BoardHeadline("Out for delivery", null), headline(CanonicalStatus.OUT_FOR_DELIVERY, null))
        assertEquals(BoardHeadline("Delivered in Pune", null), headline(CanonicalStatus.DELIVERED, at(10)))
    }

    @Test
    fun headline_ofADeliveredPackage_addsTheDayItArrived() {
        fun arrived(epochMillis: Long) = ArrivalBoardCopy.headline(
            CanonicalStatus.DELIVERED,
            etaEpochMillis = at(10),
            place = "Pune",
            nowEpochMillis = now,
            zone = zone,
            deliveredAtEpochMillis = epochMillis,
        ).detail

        assertEquals("Today", arrived(at(14, 9)))
        assertEquals("Yesterday", arrived(at(13, 9)))
        assertEquals("Thursday, 9 November", arrived(at(9)))
    }

    @Test
    fun headline_afterTheDatePassed_saysItIsLate() {
        assertEquals(
            BoardHeadline("Running late", "Expected Sun, 12 Nov"),
            headline(CanonicalStatus.IN_TRANSIT, at(12)),
        )
    }

    @Test
    fun headline_ofAMissedDelivery_isNotReplacedByTheDate() {
        assertEquals(
            BoardHeadline("Delivery attempted", "Expected Thu, 16 Nov"),
            headline(CanonicalStatus.ATTEMPT_MISSED, at(16)),
        )
    }

    @Test
    fun reachedStep_isUnknownWhenThePackageIsNotMovingForward() {
        assertEquals(DeliveryStep.ON_THE_WAY, DeliveryStep.reached(CanonicalStatus.AT_HUB))
        assertNull(DeliveryStep.reached(CanonicalStatus.CREATED))
        assertNull(DeliveryStep.reached(CanonicalStatus.RETURN_IN_PROGRESS))
    }

    private fun board(vararg shipments: Shipment) = ArrivalBoard.build(shipments.toList(), now, zone)

    private fun date(eta: Long?) = ArrivalBoardCopy.date(CanonicalStatus.IN_TRANSIT, eta, now, zone)

    private fun headline(status: CanonicalStatus, eta: Long?) =
        ArrivalBoardCopy.headline(status, eta, "Pune", now, zone)

    private fun at(day: Int, hour: Int = 0): Long =
        LocalDateTime.of(2023, 11, day, hour, 0).toInstant(zone).toEpochMilli()

    private fun parcel(id: String, status: CanonicalStatus = CanonicalStatus.IN_TRANSIT, eta: Long? = null) =
        Shipment(
            id = ShipmentId(id),
            trackingNumber = TrackingNumber("000$id"),
            courierId = CourierId.Delhivery,
            title = null,
            status = status,
            etaEpochMillis = eta,
            isFavorite = false,
            notes = null,
            lastRefreshedAtEpochMillis = null,
            lastAttemptAtEpochMillis = null,
            lastErrorCode = null,
            lastErrorMessage = null,
            contentFingerprint = null,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
            deliveredAtEpochMillis = null,
            notificationEnabled = true,
            manualDelivered = false,
        )
}
