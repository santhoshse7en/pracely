package com.pracely.courier.registry

import com.pracely.courier.allcargo.AllcargoCourierProvider
import com.pracely.courier.bluedart.BlueDartCourierProvider
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.dtdc.DtdcCourierProvider
import com.pracely.courier.ekart.EkartCourierProvider
import com.pracely.courier.gati.GatiCourierProvider
import com.pracely.courier.indiapost.IndiaPostCourierProvider
import com.pracely.courier.shadowfax.ShadowfaxCourierProvider
import com.pracely.courier.shreemaruti.ShreeMarutiCourierProvider
import com.pracely.courier.stcourier.StCourierCourierProvider
import com.pracely.courier.trackon.TrackonCourierProvider
import com.pracely.courier.valmo.ValmoCourierProvider
import com.pracely.courier.xpressbees.XpressbeesCourierProvider
import com.pracely.courier.zopoxo.ZopoxoCourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Routing tests across the full production registry: the top suggestion for a
 * given tracking-number shape must be stable, because the Add screen's default
 * courier follows the strongest match.
 */
class CourierDetectionTest {

    private val registry = DefaultCourierRegistry(
        providers = listOf(
            DelhiveryCourierProvider(httpClient = OkHttpClient()),
            EkartCourierProvider(httpClient = OkHttpClient()),
            BlueDartCourierProvider(httpClient = OkHttpClient()),
            DtdcCourierProvider(),
            XpressbeesCourierProvider(),
            ShadowfaxCourierProvider(),
            ValmoCourierProvider(),
            GatiCourierProvider(),
            AllcargoCourierProvider(),
            ShreeMarutiCourierProvider(),
            StCourierCourierProvider(),
            TrackonCourierProvider(),
            IndiaPostCourierProvider(),
            ZopoxoCourierProvider(),
        ),
    )

    @Test
    fun delhiveryWaybill_12digits_topMatchIsDelhivery() {
        val results = registry.detect(TrackingNumber("100000000001"))
        assertEquals(CourierId.Delhivery, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun ekartId_fmpcPrefix_topMatchIsEkart() {
        val results = registry.detect(TrackingNumber("FMPC0000000001"))
        assertEquals(CourierId.Ekart, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun ekartId_lowercase_isNormalized() {
        val results = registry.detect(TrackingNumber("fmpc2427425830"))
        assertEquals(CourierId.Ekart, results.first().courierId)
    }

    @Test
    fun dtdcConsignment_letterPlusDigits_topMatchIsDtdc() {
        val results = registry.detect(TrackingNumber("D1000000001"))
        assertEquals(CourierId.Dtdc, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun xpressbeesXbPrefix_topMatchIsXpressbees() {
        val results = registry.detect(TrackingNumber("XB123456789012"))
        assertEquals(CourierId.Xpressbees, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun shadowfaxSfPrefix_topMatchIsShadowfax() {
        val results = registry.detect(TrackingNumber("SF0000000001SIN"))
        assertEquals(CourierId.Shadowfax, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun valmoVlPrefix_topMatchIsValmo() {
        val results = registry.detect(TrackingNumber("VL0000000000001"))
        assertEquals(CourierId.Valmo, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun trackonShortNumeric_isAmongCandidates() {
        val results = registry.detect(TrackingNumber("123456789"))
        // 9-digit: Gati HIGH wins over Trackon HIGH by registration order.
        assertEquals(CourierId.Gati, results.first().courierId)
        assertTrue(results.any { it.courierId == CourierId.Trackon })
    }

    @Test
    fun gatiNineDigit_topMatchIsGati() {
        val results = registry.detect(TrackingNumber("400000001"))
        assertEquals(CourierId.Gati, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
        assertTrue(results.any { it.courierId == CourierId.Allcargo })
    }

    @Test
    fun shreeMarutiSmPrefix_topMatchIsShreeMaruti() {
        val results = registry.detect(TrackingNumber("SM1000000001"))
        assertEquals(CourierId.ShreeMaruti, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun indiaPostArticle_s10Shape_topMatchIsIndiaPost() {
        val results = registry.detect(TrackingNumber("EE123456789IN"))
        assertEquals(CourierId.IndiaPost, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun blueDartAwb_11digits_topMatchIsBlueDart() {
        // 11 digits is Blue Dart's standard AWB shape (e.g. 10000000002);
        // Delhivery starts at 12, so Blue Dart must win this routing.
        // ST Courier also uses 11-digit AWBs at MEDIUM — must remain a candidate.
        val results = registry.detect(TrackingNumber("10000000002"))
        assertEquals(CourierId.BlueDart, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
        assertTrue(results.any { it.courierId == CourierId.StCourier })
    }

    @Test
    fun stCourierPrefix_topMatchIsStCourier() {
        val results = registry.detect(TrackingNumber("ST1234567890"))
        assertEquals(CourierId.StCourier, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
    }

    @Test
    fun tenDigitNumber_suggestsBlueDartAmongCandidates() {
        // 10-digit AWBs are outside Delhivery's strict range; Blue Dart must be
        // in the candidate list even when it doesn't win the tie.
        val results = registry.detect(TrackingNumber("1234567890"))
        assertTrue(results.any { it.courierId == CourierId.BlueDart })
    }

    @Test
    fun garbage_matchesNothingStrongly() {
        val results = registry.detect(TrackingNumber("!!!"))
        assertTrue(results.isEmpty())
    }

    @Test
    fun xpressbeesMeeshoSeries_15digit134_topMatchIsXpressbees() {
        // Real Meesho / XB Rider SMS AWB shape (e.g. 134000000000001).
        val results = registry.detect(TrackingNumber("134000000000001"))
        assertEquals(CourierId.Xpressbees, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
        assertTrue(results.none { it.courierId == CourierId.Delhivery })
    }

    @Test
    fun strongestMatchSortsFirst() {
        // 14-digit Xpressbees series: Xpressbees claims HIGH; Delhivery must not.
        val results = registry.detect(TrackingNumber("14300000000001"))
        assertEquals(CourierId.Xpressbees, results.first().courierId)
        assertEquals(DetectionConfidence.HIGH, results.first().confidence)
        val ordinals = results.map { it.confidence.ordinal }
        assertEquals(ordinals, ordinals.sorted())
    }

    @Test
    fun websiteFallback_existsForAllProviders() {
        val number = TrackingNumber("FMPC0000000001")
        registry.all().forEach { provider ->
            val url = provider.trackingWebsiteUrl(number)
            assertTrue("${provider.id.value} must expose a website fallback", !url.isNullOrBlank())
        }
    }
}
