package com.pracely.core

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.displayLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonicalStatusTest {
    @Test
    fun delivered_isTerminal() {
        assertTrue(CanonicalStatus.DELIVERED.isTerminal)
        assertTrue(CanonicalStatus.CANCELLED.isTerminal)
        assertFalse(CanonicalStatus.FAILED.isTerminal)
        assertFalse(CanonicalStatus.IN_TRANSIT.isTerminal)
        assertFalse(CanonicalStatus.ATTEMPT_MISSED.isTerminal)
        assertFalse(CanonicalStatus.RESCHEDULED.isTerminal)
    }

    @Test
    fun intelligenceStatuses_havePlainLanguageLabels() {
        assertEquals("Shipment rerouted", CanonicalStatus.REROUTED.displayLabel())
        assertEquals("Delivery attempt missed", CanonicalStatus.ATTEMPT_MISSED.displayLabel())
        assertEquals("Delivery rescheduled", CanonicalStatus.RESCHEDULED.displayLabel())
        assertEquals("Returning to sender", CanonicalStatus.RETURN_IN_PROGRESS.displayLabel())
        assertEquals("Returned to sender", CanonicalStatus.RETURNED.displayLabel())
    }
}
