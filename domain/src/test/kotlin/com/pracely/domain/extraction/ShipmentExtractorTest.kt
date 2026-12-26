package com.pracely.domain.extraction

import com.google.common.truth.Truth.assertThat
import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.courier.DetectionResult
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.merchant.MerchantRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierAccess
import com.pracely.domain.model.CourierCapability
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Test

class ShipmentExtractorTest {

    /** Mirrors production detection shapes without depending on :courier. */
    private val registry = object : CourierRegistry {
        private val providers = listOf(
            fakeProvider(CourierId.Delhivery) { n ->
                when {
                    n.matches(Regex("^(133|134|143)\\d{11,12}$")) -> DetectionConfidence.NONE
                    n.matches(Regex("^\\d{11,15}$")) -> DetectionConfidence.HIGH
                    n.matches(Regex("^[A-Za-z0-9]{10,20}$")) -> DetectionConfidence.MEDIUM
                    else -> DetectionConfidence.NONE
                }
            },
            fakeProvider(CourierId.Ekart) { n ->
                if (n.matches(Regex("^[A-Z]{4}\\d{10,13}$"))) DetectionConfidence.HIGH else DetectionConfidence.NONE
            },
            fakeProvider(CourierId.Dtdc) { n ->
                if (n.matches(Regex("^[A-Z]\\d{8,10}$"))) DetectionConfidence.HIGH else DetectionConfidence.NONE
            },
            fakeProvider(CourierId.BlueDart) { n ->
                if (n.matches(Regex("^\\d{10}$"))) DetectionConfidence.MEDIUM else DetectionConfidence.NONE
            },
            fakeProvider(CourierId.Xpressbees) { n ->
                when {
                    n.matches(Regex("^XB\\d{9,13}$")) -> DetectionConfidence.HIGH
                    n.matches(Regex("^(133|134|143)\\d{11,12}$")) -> DetectionConfidence.HIGH
                    else -> DetectionConfidence.NONE
                }
            },
            fakeProvider(CourierId.Gati) { n ->
                if (n.matches(Regex("^\\d{9}$"))) DetectionConfidence.MEDIUM else DetectionConfidence.NONE
            },
            fakeProvider(CourierId.Zopoxo) { DetectionConfidence.NONE },
        )

        override fun all(): List<CourierProvider> = providers

        override fun find(id: CourierId): CourierProvider? = providers.firstOrNull { it.id == id }

        override fun detect(trackingNumber: TrackingNumber): List<DetectionResult> =
            providers.map { it.detect(trackingNumber) }
                .filter { it.confidence != DetectionConfidence.NONE }
                .sortedBy { it.confidence.ordinal }
    }

    private val extractor = ShipmentExtractor(registry)

    @Test
    fun ekartUpdateFromMyntra_ignoresTheAgentsPhoneAndPin() {
        val candidate = extractor.extract(
            "Ekart Update : Sample Cotton Shirt:B... with tracking ID MYEP0000000001 from Myntra, " +
                "will be delivered by 11pm today by agent (08000000000, PIN 000)",
        )

        assertThat(candidate.trackingNumber).isEqualTo(TrackingNumber("MYEP0000000001"))
        assertThat(candidate.courierId).isEqualTo(CourierId.Ekart)
        assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("myntra"))
        assertThat(candidate.statusHint).isNotEqualTo(CanonicalStatus.DELIVERED)
    }

    @Test
    fun ajioSms_extractsMerchantOrderAwbAndStatus() {
        val candidate = extractor.extract(
            """
            Hi! Your order 1200000001 from Ajio
            (AWB: 100000000000001)
            is out for delivery today.
            """.trimIndent(),
        )
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("ajio"))
        assertThat(candidate.merchant?.category).isEqualTo(ShoppingCategory.FASHION)
        assertThat(candidate.orderId).isEqualTo("1200000001")
        assertThat(candidate.trackingNumber).isEqualTo(TrackingNumber("100000000000001"))
        assertThat(candidate.courierId).isEqualTo(CourierId.Delhivery)
        assertThat(candidate.statusHint).isEqualTo(CanonicalStatus.OUT_FOR_DELIVERY)
        assertThat(candidate.suggestedTitle).isEqualTo("AJIO order")
        assertThat(candidate.isTrackable).isTrue()
    }

    @Test
    fun `a message that names nothing suggests no name`() {
        val candidate = extractor.extract("Your order is shipped via Delhivery AWB 100200300400888")
        assertThat(candidate.trackingNumber).isEqualTo(TrackingNumber("100200300400888"))
        assertThat(candidate.suggestedTitle).isNull()
    }

    @Test
    fun bareTrackingNumber_detectsCourier() {
        val candidate = extractor.extract("100000000000001")
        assertThat(candidate.trackingNumber?.value).isEqualTo("100000000000001")
        assertThat(candidate.courierId).isEqualTo(CourierId.Delhivery)
        assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
    }

    @Test
    fun courierUrl_extractsAwbAndCourier() {
        val candidate = extractor.extract(
            "Track here: https://www.delhivery.com/track/package/100000000000001 today",
        )
        assertThat(candidate.trackingNumber?.value).isEqualTo("100000000000001")
        assertThat(candidate.courierId).isEqualTo(CourierId.Delhivery)
        assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
    }

    @Test
    fun ekartUrl_extractsTrackingId() {
        val candidate = extractor.extract("https://ekartlogistics.com/track/FMPC0000000001")
        assertThat(candidate.trackingNumber?.value).isEqualTo("FMPC0000000001")
        assertThat(candidate.courierId).isEqualTo(CourierId.Ekart)
    }

    @Test
    fun nykaaSms_beautyCategoryAndLabeledAwb() {
        val candidate = extractor.extract(
            "Nykaa: your order NYK-8837 has been shipped via Delhivery. Tracking no 10000000000001.",
        )
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("nykaa"))
        assertThat(candidate.merchant?.category).isEqualTo(ShoppingCategory.BEAUTY)
        assertThat(candidate.orderId).isEqualTo("NYK-8837")
        assertThat(candidate.trackingNumber?.value).isEqualTo("10000000000001")
        assertThat(candidate.statusHint).isEqualTo(CanonicalStatus.IN_TRANSIT)
    }

    @Test
    fun labeledProseWord_isNotMistakenForTracking() {
        val candidate = extractor.extract("See tracking information on our website for updates")
        assertThat(candidate.trackingNumber).isNull()
    }

    @Test
    fun orderIdProse_isNotMistakenForOrderId() {
        val candidate = extractor.extract("Thanks for your order from Nykaa!")
        assertThat(candidate.orderId).isNull()
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("nykaa"))
    }

    @Test
    fun deliveredSms_hintsDelivered() {
        val candidate = extractor.extract("Your Ekart shipment FMPC0000000001 was delivered today.")
        assertThat(candidate.statusHint).isEqualTo(CanonicalStatus.DELIVERED)
        assertThat(candidate.courierId).isEqualTo(CourierId.Ekart)
    }

    @Test
    fun willBeDelivered_doesNotHintDelivered() {
        val candidate = extractor.extract("Your package FMPC0000000001 will be delivered tomorrow.")
        assertThat(candidate.statusHint).isNotEqualTo(CanonicalStatus.DELIVERED)
    }

    @Test
    fun blankInput_returnsEmpty() {
        assertThat(extractor.extract("   ").isEmpty).isTrue()
    }

    @Test
    fun ambiguousAwb_prefersMerchantsTypicalCourier() {
        // The Derma Co ships Blue Dart only. A 10-digit AWB is ambiguous
        // (fake Delhivery loose MEDIUM vs Blue Dart MEDIUM, registry order
        // would pick Delhivery) — merchant intelligence breaks the tie.
        val candidate = extractor.extract("The Derma Co: your order shipped. AWB: 1234567890")
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("dermaco"))
        assertThat(candidate.courierId).isEqualTo(CourierId.BlueDart)
    }

    @Test
    fun highConfidenceDetection_isNeverOverriddenByMerchantHint() {
        // Ekart FMPC prefix is HIGH confidence; Nykaa's typical couriers must not override it.
        val candidate = extractor.extract("Nykaa order shipped. AWB: FMPC0000000001")
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("nykaa"))
        assertThat(candidate.courierId).isEqualTo(CourierId.Ekart)
    }

    @Test
    fun trackingNumberDoublingAsOrderId_isNotDuplicated() {
        // When the same token is both "order" and AWB, keep it as tracking only.
        val candidate = extractor.extract("Order 100000000000001 shipped. AWB 100000000000001")
        assertThat(candidate.trackingNumber?.value).isEqualTo("100000000000001")
        assertThat(candidate.orderId).isNull()
    }

    @Test
    fun meeshoXpressbeesRiderSms_extractsAwbAsXpressbees() {
        val candidate = extractor.extract(
            """
            XB Rider (9000000000) is waiting at your address to deliver your order from Meesho AWB:  134000000000001, OTP - 865787. XpressBees
            """.trimIndent(),
        )
        assertThat(candidate.trackingNumber?.value).isEqualTo("134000000000001")
        assertThat(candidate.courierId).isEqualTo(CourierId.Xpressbees)
        assertThat(candidate.merchant?.id).isEqualTo(MerchantId("meesho"))
        assertThat(candidate.statusHint).isEqualTo(CanonicalStatus.OUT_FOR_DELIVERY)
        // OTP / rider phone must not steal the AWB
        assertThat(candidate.trackingNumber?.value).isNotEqualTo("865787")
        assertThat(candidate.trackingNumber?.value).isNotEqualTo("9000000000")
    }

    @Test
    fun courierNameInsideAnotherWord_isNotACourierName() {
        val candidate = extractor.extract("Open navigation, reference 1234567890")
        assertThat(candidate.courierId).isNotEqualTo(CourierId.Gati)
        assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.MEDIUM)
    }

    @Test
    fun courierNameAsAWordOrWebsite_namesTheCourier() {
        listOf(
            "Sent with GATI, reference 1234567890" to CourierId.Gati,
            "See www.gati.com for 1234567890" to CourierId.Gati,
            "See ekartlogistics.com for 1234567890" to CourierId.Ekart,
        ).forEach { (text, courier) ->
            val candidate = extractor.extract(text)
            assertThat(candidate.courierId).isEqualTo(courier)
            assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
        }
    }

    @Test
    fun zopoxoLink_goesToTheCourierCarryingTheParcel() {
        listOf(
            "https://trackorder.zopoxo.com/#/tracking/order?awbnumber=D1000000001&guid=0000-01" to CourierId.Dtdc,
            "Track your order: https://trackorder.zopoxo.com/#/tracking/order?awbnumber=D1000000001" to CourierId.Dtdc,
            "Zopoxo update: AWB D1000000001 is on the way" to CourierId.Dtdc,
            "Zopoxo update: 1234567890 was sent with Blue Dart" to CourierId.BlueDart,
        ).forEach { (text, courier) ->
            val candidate = extractor.extract(text)
            assertThat(candidate.courierId).isEqualTo(courier)
            assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
        }
    }

    @Test
    fun zopoxoLink_staysWithZopoxoWhenTheNumberDoesNotSettleTheCourier() {
        listOf(
            "https://trackorder.zopoxo.com/#/tracking/order?awbnumber=1234567890&guid=0000-01",
            "Zopoxo update: AWB 1234567890 is on the way",
        ).forEach { text ->
            val candidate = extractor.extract(text)
            assertThat(candidate.trackingNumber).isEqualTo(TrackingNumber("1234567890"))
            assertThat(candidate.courierId).isEqualTo(CourierId.Zopoxo)
            assertThat(candidate.courierConfidence).isEqualTo(DetectionConfidence.HIGH)
        }
    }

    @Test
    fun productNameFromSms_beatsGenericMerchantOrder() {
        val candidate = extractor.extract(
            """
            Hi! Your Nike Air Max is out for delivery today from Ajio.
            AWB: 100000000000001
            """.trimIndent(),
        )
        assertThat(candidate.suggestedTitle).isEqualTo("AJIO · Nike Air Max")
    }

    @Test
    fun quotedProductName_isUsedAsTitle() {
        val candidate = extractor.extract(
            """
            Nykaa: your order "Vitamin C Serum" has been shipped.
            Tracking ID: 100000000000001
            """.trimIndent(),
        )
        assertThat(candidate.suggestedTitle).isEqualTo("Nykaa · Vitamin C Serum")
    }

    private fun fakeProvider(
        courierId: CourierId,
        detector: (String) -> DetectionConfidence,
    ): CourierProvider = object : CourierProvider {
        override val id: CourierId = courierId
        override val displayName: String = courierId.value
        override val access: CourierAccess = CourierAccess.DIRECT
        override val capabilities: Set<CourierCapability> = setOf(CourierCapability.DETECT)

        override fun detect(trackingNumber: TrackingNumber): DetectionResult =
            DetectionResult(id, detector(trackingNumber.value.trim().uppercase()))

        override suspend fun track(trackingNumber: TrackingNumber): Outcome<TrackingSnapshot> =
            Outcome.Failure(DomainError.Unsupported())
    }
}

class MerchantRegistryTest {

    @Test
    fun detectsMerchantsCaseInsensitively() {
        assertThat(MerchantRegistry.detect("Your NYKAA order is here")?.id).isEqualTo(MerchantId("nykaa"))
        assertThat(MerchantRegistry.detect("delivery from ajio today")?.id).isEqualTo(MerchantId("ajio"))
        assertThat(MerchantRegistry.detect("Blinkit: groceries arriving")?.id).isEqualTo(MerchantId("blinkit"))
    }

    @Test
    fun longestKeywordWins() {
        // "Nykaa Fashion" must not resolve to plain Nykaa.
        assertThat(MerchantRegistry.detect("Your Nykaa Fashion order shipped")?.id)
            .isEqualTo(MerchantId("nykaafashion"))
    }

    @Test
    fun senderBeatsProductBrand() {
        // Nykaa is the merchant; Minimalist is the product's brand. The sender
        // leads the SMS, so the earliest mention must win.
        assertThat(
            MerchantRegistry.detect(
                "Nykaa: your order with Minimalist Vitamin C Serum has been shipped",
            )?.id,
        ).isEqualTo(MerchantId("nykaa"))
    }

    @Test
    fun wordBoundariesPreventFalsePositives() {
        // "shatira" contains "tira" but is not the merchant.
        assertThat(MerchantRegistry.detect("delivery to shatira apartments")).isNull()
        // "amazonian" is not Amazon.
        assertThat(MerchantRegistry.detect("the amazonian rainforest")).isNull()
    }

    @Test
    fun unknownText_returnsNull() {
        assertThat(MerchantRegistry.detect("random text with nothing")).isNull()
    }

    @Test
    fun genericWords_neverMatchBrands() {
        // "noise", "plum", "lifestyle", "apple" as plain words are prose, not merchants.
        assertThat(MerchantRegistry.detect("there was noise outside")).isNull()
        assertThat(MerchantRegistry.detect("a plum and an apple in the basket")).isNull()
        assertThat(MerchantRegistry.detect("healthy lifestyle tips")).isNull()
    }

    @Test
    fun beautyEcosystem_isRecognized() {
        assertThat(MerchantRegistry.detect("Maccaron: your K-beauty order shipped")?.id)
            .isEqualTo(MerchantId("maccaron"))
        assertThat(MerchantRegistry.detect("Smytten trial box on the way")?.id)
            .isEqualTo(MerchantId("smytten"))
        assertThat(MerchantRegistry.detect("Your Dot & Key sunscreen was packed")?.id)
            .isEqualTo(MerchantId("dotandkey"))
        assertThat(MerchantRegistry.detect("Foxtale order confirmed")?.id)
            .isEqualTo(MerchantId("foxtale"))
    }

    @Test
    fun catalogIntegrity_idsUniqueAndKeywordsPresent() {
        val ids = MerchantRegistry.all.map { it.id.value }
        assertThat(ids).containsNoDuplicates()
        MerchantRegistry.all.forEach { merchant ->
            assertThat(merchant.keywords).isNotEmpty()
            assertThat(merchant.brandColorArgb).isNotNull()
            assertThat(merchant.website).isNotNull()
        }
    }
}
