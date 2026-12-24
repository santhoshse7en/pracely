package com.pracely.courier

import com.pracely.courier.fake.FakeCourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.TrackingNumber
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeCourierProviderTest {
    private val provider = FakeCourierProvider()

    @Test
    fun detect_highConfidenceForFakePrefix() {
        val result = provider.detect(TrackingNumber("FAKE123"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun track_returnsSnapshot() = runBlocking {
        val outcome = provider.track(TrackingNumber("FAKE123"))
        assertTrue(outcome is com.pracely.domain.result.Outcome.Success)
    }
}
