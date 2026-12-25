package com.pracely.android.ui.clipboard

import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentFilter
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardOffersTest {

    private val registry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider()))
    private val readRepository = FakeShipmentReadRepository()
    private val offers =
        ClipboardOffers(ClipboardSuggester(ShipmentExtractor(registry), registry), readRepository)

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

    private fun sampleShipment() = mockk<Shipment> {
        every { trackingNumber } returns TrackingNumber("123456789012")
    }
}
