package com.pracely.android.feature.review

import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeUserPreferencesRepository
import com.pracely.domain.insights.InsightShipmentInput
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class ReviewPrompterTest {

    private val now = 1_800_000_000_000L
    private val readRepository = FakeShipmentReadRepository().apply {
        insightShipments = List(2) { tracked() }
    }
    private val preferences = FakeUserPreferencesRepository()
    private val prompter = ReviewPrompter(readRepository, preferences)

    @Test
    fun asksAfterViewingARecentDelivery() = runTest {
        prompter.onShipmentViewed(shipment())
        assertTrue(prompter.consumeDuePrompt(now))
    }

    @Test
    fun staysQuietUntilADeliveryIsViewed() = runTest {
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun oneViewAllowsOnlyOneAttempt() = runTest {
        prompter.onShipmentViewed(shipment())
        prompter.consumeDuePrompt(now)
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun viewingAnotherPackageCancelsThePrompt() = runTest {
        prompter.onShipmentViewed(shipment())
        prompter.onShipmentViewed(shipment(status = CanonicalStatus.IN_TRANSIT))
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun ignoresReturnsAndPackagesMarkedByHand() = runTest {
        prompter.onShipmentViewed(shipment(status = CanonicalStatus.RETURNED))
        assertFalse(prompter.consumeDuePrompt(now))
        prompter.onShipmentViewed(shipment(manualDelivered = true))
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun ignoresOldDeliveries() = runTest {
        prompter.onShipmentViewed(shipment(deliveredAt = daysAgo(8)))
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun waitsForASecondDeliveryPracelyTracked() = runTest {
        readRepository.insightShipments = listOf(tracked(), tracked(manualDelivered = true))
        prompter.onShipmentViewed(shipment())
        assertFalse(prompter.consumeDuePrompt(now))
    }

    @Test
    fun waitsFourMonthsBeforeAskingAgain() = runTest {
        preferences.setLastReviewPromptAt(daysAgo(119))
        prompter.onShipmentViewed(shipment())
        assertFalse(prompter.consumeDuePrompt(now))

        preferences.setLastReviewPromptAt(daysAgo(120))
        prompter.onShipmentViewed(shipment())
        assertTrue(prompter.consumeDuePrompt(now))
    }

    @Test
    fun rememberingAPromptStartsTheWait() = runTest {
        prompter.onPromptLaunched(now)
        prompter.onShipmentViewed(shipment())
        assertFalse(prompter.consumeDuePrompt(now))
    }

    private fun daysAgo(days: Long) = now - TimeUnit.DAYS.toMillis(days)

    private fun tracked(manualDelivered: Boolean = false) = InsightShipmentInput(
        courierId = CourierId("delhivery"),
        status = CanonicalStatus.DELIVERED,
        createdAtEpochMillis = 0L,
        deliveredAtEpochMillis = 1L,
        archived = false,
        manualDelivered = manualDelivered,
        lastActivityEpochMillis = 1L,
        eventLocations = emptyList(),
    )

    private fun shipment(
        status: CanonicalStatus = CanonicalStatus.DELIVERED,
        manualDelivered: Boolean = false,
        deliveredAt: Long = daysAgo(1),
    ) = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("1234567890"),
        courierId = CourierId("delhivery"),
        title = null,
        status = status,
        etaEpochMillis = null,
        isFavorite = false,
        notes = null,
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L,
        deliveredAtEpochMillis = deliveredAt,
        notificationEnabled = true,
        manualDelivered = manualDelivered,
    )
}
