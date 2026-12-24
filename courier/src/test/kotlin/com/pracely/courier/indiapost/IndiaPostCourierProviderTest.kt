package com.pracely.courier.indiapost

import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.TrackingNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndiaPostCourierProviderTest {

    private val provider = IndiaPostCourierProvider()

    @Test
    fun speedPost_isHighConfidence() {
        val result = provider.detect(TrackingNumber("EE123456789IN"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun registeredPost_isHighConfidence() {
        val result = provider.detect(TrackingNumber("RA403807171IN"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun hyphenatedReceipt_isMedium() {
        val result = provider.detect(TrackingNumber("EE-123456789-IN"))
        assertEquals(DetectionConfidence.MEDIUM, result.confidence)
    }

    @Test
    fun lowercase_isNormalized() {
        val result = provider.detect(TrackingNumber("em403807171in"))
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test
    fun delhiveryShape_isNotIndiaPost() {
        val result = provider.detect(TrackingNumber("190418298282"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun shadowfaxShape_isNotIndiaPost() {
        val result = provider.detect(TrackingNumber("SF3487236798SIN"))
        assertEquals(DetectionConfidence.NONE, result.confidence)
    }

    @Test
    fun websiteUrl_includesArticle() {
        val url = provider.trackingWebsiteUrl(TrackingNumber("EE123456789IN"))
        assertTrue(url.contains("EE123456789IN"))
        assertTrue(url.startsWith("https://www.indiapost.gov.in/track-result/article-number/"))
    }
}
