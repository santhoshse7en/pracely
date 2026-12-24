package com.pracely.domain.intelligence

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturnInsightBuilderTest {

    @Test
    fun detectsCustomerUnavailableReason() {
        val reason = ReturnInsightBuilder.detectReason(
            listOf(EventSignal(CanonicalStatus.FAILED, "Consignee not available")),
        )
        assertEquals("Customer unavailable", reason)
    }

    @Test
    fun build_inProgress_hasEstimatedReturn() {
        val insight = ReturnInsightBuilder.build(
            status = CanonicalStatus.RETURN_IN_PROGRESS,
            events = emptyList(),
            etaEpochMillis = null,
        )
        assertEquals("Returning to sender", insight?.headline)
        assertEquals("2–4 days", insight?.estimatedReturn)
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
}
