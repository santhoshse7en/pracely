package com.pracely.android.ui.clipboard

import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.repository.ShipmentReadRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardOffersTest {

    private val registry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider()))
    private val readRepository = FakeShipmentReadRepository()
    private val suggester = ClipboardSuggester(ShipmentExtractor(registry), registry)
    private val offers = ClipboardOffers(suggester, readRepository)

    @Test
    fun copiedTrackingNumber_isOffered_andReadOnlyOnce() = runTest {
        var reads = 0
        val copied = CopiedItem(copiedAtEpochMillis = 1_000L) {
            reads++
            "123456789012"
        }

        offers.check(copied, nowEpochMillis = 2_000L)
        assertEquals("Found Delhivery tracking number", offers.current.value?.label)
        offers.check(copied, nowEpochMillis = 3_000L)
        assertEquals("Found Delhivery tracking number", offers.current.value?.label)

        offers.dismiss()
        offers.check(copied, nowEpochMillis = 4_000L)
        assertNull(offers.current.value)
        assertEquals(1, reads)
    }

    @Test
    fun oldCopiedText_isNeverRead() = runTest {
        val copied = CopiedItem(copiedAtEpochMillis = 0L) { error("must not be read") }

        offers.check(copied, nowEpochMillis = 61 * 60 * 1_000L)

        assertNull(offers.current.value)
    }

    @Test
    fun copiedNumber_alreadyTracked_isNotOffered() = runTest {
        val tracked = sampleShipment()
        val copied = CopiedItem(copiedAtEpochMillis = 1_000L) { "123456789012" }
        offers.check(copied, nowEpochMillis = 2_000L)
        assertNotNull(offers.current.value)

        // Added some other way since: the offer goes the next time Home is in front.
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = listOf(tracked)
        offers.check(copied, nowEpochMillis = 3_000L)

        assertNull(offers.current.value)
    }

    @Test
    fun copyingSomethingElse_removesTheOffer() = runTest {
        offers.check(CopiedItem(1_000L) { "123456789012" }, nowEpochMillis = 2_000L)
        offers.check(CopiedItem(2_500L) { "buy milk" }, nowEpochMillis = 3_000L)
        assertNull(offers.current.value)
    }

    @Test
    fun checkCutShort_stillOffersTheNumberNextTime() = runTest {
        val lookup = SlowFirstLookup(readRepository) { awaitCancellation() }
        val offers = ClipboardOffers(suggester, lookup)
        var reads = 0
        val copied = CopiedItem(copiedAtEpochMillis = 1_000L) {
            reads++
            "123456789012"
        }

        // Home leaves the front while the number is being looked up.
        val check = launch { offers.check(copied, nowEpochMillis = 2_000L) }
        lookup.started.await()
        check.cancelAndJoin()
        assertNull(offers.current.value)

        offers.check(copied, nowEpochMillis = 3_000L)
        assertNotNull(offers.current.value)
        assertEquals(1, reads)
    }

    @Test
    fun dismissedDuringTheLookup_staysDismissed() = runTest {
        val finishLookup = CompletableDeferred<Unit>()
        val lookup = SlowFirstLookup(readRepository) { finishLookup.await() }
        val offers = ClipboardOffers(suggester, lookup)
        val copied = CopiedItem(copiedAtEpochMillis = 1_000L) { "123456789012" }

        val check = launch { offers.check(copied, nowEpochMillis = 2_000L) }
        lookup.started.await()
        offers.dismiss()
        finishLookup.complete(Unit)
        check.join()

        assertNull(offers.current.value)
    }

    private class SlowFirstLookup(
        private val delegate: ShipmentReadRepository,
        private val wait: suspend () -> Unit,
    ) : ShipmentReadRepository by delegate {
        val started = CompletableDeferred<Unit>()

        override suspend fun findByTrackingNumber(trackingNumber: TrackingNumber, courierId: CourierId?): Shipment? {
            if (started.complete(Unit)) wait()
            return delegate.findByTrackingNumber(trackingNumber, courierId)
        }
    }

    private fun sampleShipment() = mockk<Shipment> {
        every { trackingNumber } returns TrackingNumber("123456789012")
    }
}
