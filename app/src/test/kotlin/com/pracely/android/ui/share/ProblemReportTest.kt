package com.pracely.android.ui.share

import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemReportTest {

    @Test
    fun failedCheck_saysWhatWentWrong() {
        assertEquals(
            """
            Courier: Ekart
            Number pattern: AAAA0000000000
            Status shown: In transit
            Last check: failed · network · Ekart HTTP 503
            Pracely 2.0.0, Android 16
            """.trimIndent(),
            details(errorCode = "network", errorMessage = "Ekart HTTP 503"),
        )
    }

    @Test
    fun workingCheck_isReportedAsSuch() {
        assertTrue(details(null, null).contains("Last check: worked"))
    }

    @Test
    fun numbersInTheCouriersMessage_areRemoved() {
        listOf(
            "No shipment for FMPC1234567890",
            "No shipment for fmpc1234567890.",
            "No shipment for 1234567890",
            "No shipment for FMPC 1234 567 890",
            "Call +91 98765 43210",
            "Call 98765-43210",
        ).forEach { message ->
            val report = details("not_found", message)
            assertTrue(report, report.contains("[number removed]"))
            assertFalse(report, Regex("""[1-9]\d{2,}""").containsMatchIn(report))
        }
    }

    @Test
    fun nameAndNotes_stayOut() {
        val report = details("parse", "Invalid JSON from Ekart")
        assertFalse(report.contains("Running shoes"))
        assertFalse(report.contains("neighbour"))
    }

    private fun details(errorCode: String?, errorMessage: String?) = problemReportDetails(
        shipment = shipment.copy(lastErrorCode = errorCode, lastErrorMessage = errorMessage),
        courierName = "Ekart",
        appVersion = "2.0.0",
        androidVersion = "16",
    )

    private val shipment = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("FMPC1234567890"),
        courierId = CourierId.Ekart,
        title = "Running shoes",
        status = CanonicalStatus.IN_TRANSIT,
        etaEpochMillis = null,
        isFavorite = false,
        notes = "Leave it with the neighbour",
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        deliveredAtEpochMillis = null,
        notificationEnabled = true,
        manualDelivered = false,
    )
}
