package com.pracely.domain.intelligence

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class ReturnInsightBuilderTest {

    @Test
    fun detectsCustomerUnavailableReason() {
        val reason = ReturnInsightBuilder.detectReason(
            listOf(EventSignal(CanonicalStatus.FAILED, "Consignee not available")),
        )
        assertEquals("Customer unavailable", reason)
    }

    @Test
    fun build_inProgress_withoutACourierDate_estimatesNothing() {
        val insight = ReturnInsightBuilder.build(
            status = CanonicalStatus.RETURN_IN_PROGRESS,
            events = emptyList(),
            etaEpochMillis = null,
        )
        assertEquals("Returning to sender", insight?.headline)
        assertNull("no courier date, so no estimate", insight?.estimatedReturn)
        assertFalse(insight?.reasonProvided == true)
    }

    @Test
    fun build_returned_hasNoEta() {
        val insight = ReturnInsightBuilder.build(
            status = CanonicalStatus.RETURNED,
            events = listOf(EventSignal(CanonicalStatus.RETURNED, "Package returned")),
            etaEpochMillis = null,
        )
        assertEquals("Returned to sender", insight?.headline)
        assertNull(insight?.estimatedReturn)
    }

    @Test
    fun reasonLabel_fallsBackWhenMissing() {
        assertEquals(
            "Reason unavailable",
            ReturnInsightBuilder.reasonLabel(null),
        )
    }

    @Test
    fun returnDate_isTheCouriersDate_andNeverAPastOne() {
        val now = 1_700_000_000_000L // Tuesday 14 November 2023, UTC.
        fun estimate(eta: Long) = ReturnInsightBuilder.build(
            status = CanonicalStatus.RETURN_IN_PROGRESS,
            events = emptyList(),
            etaEpochMillis = eta,
            nowEpochMillis = now,
            zone = ZoneOffset.UTC,
        )?.estimatedReturn
        assertEquals("Tomorrow", estimate(now + 86_400_000L))
        assertEquals("Fri, 17 Nov", estimate(now + 3 * 86_400_000L))
        assertNull(estimate(now - 5 * 86_400_000L))
    }
}
