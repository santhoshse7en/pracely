package com.pracely.domain.intelligence

import com.pracely.domain.merchant.MerchantId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageIntelligenceTest {

    @Test
    fun cardProcessingCenter_becomesCreditCard() {
        val id = PackageIntelligence.infer(
            title = "Card Processing Center",
            merchantId = null,
        )
        assertEquals(PackageKind.CREDIT_CARD, id.kind)
        assertEquals("💳", id.emoji)
        assertEquals("Credit Card", id.label)
        assertEquals(
            "Credit Card",
            PackageIntelligence.displayTitle("Card Processing Center", null),
        )
    }

    @Test
    fun amazonMerchant_becomesAmazonPackage() {
        val id = PackageIntelligence.infer(null, MerchantId("amazon"))
        assertEquals(PackageKind.AMAZON_ORDER, id.kind)
        assertEquals("Amazon Package", id.label)
        assertEquals("📱", id.emoji)
    }

    @Test
    fun appleSignals_becomeAppleDelivery() {
        val id = PackageIntelligence.infer("iPhone 16 case", MerchantId("apple"))
        assertEquals(PackageKind.APPLE_DELIVERY, id.kind)
        assertEquals("🍎", id.emoji)
        assertEquals("Apple Delivery", id.label)
    }

    @Test
    fun pan_becomesGovernmentDocument() {
        val id = PackageIntelligence.infer("PAN card dispatch", null)
        assertEquals(PackageKind.GOVERNMENT_DOCUMENT, id.kind)
        assertEquals("🪪", id.emoji)
        assertEquals("PAN Card", id.label)
    }

    @Test
    fun passport_keepsWarmLabel() {
        val id = PackageIntelligence.infer("passport", null)
        assertEquals("Your passport", id.label)
    }

    @Test
    fun userChosenTitle_isPreserved() {
        assertEquals(
            "MacBook Charger",
            PackageIntelligence.displayTitle("MacBook Charger", MerchantId("amazon")),
        )
    }

    @Test
    fun iciciDebitCard_usesBankName() {
        val id = PackageIntelligence.infer("ICICI debit card dispatch", null)
        assertEquals("ICICI Debit Card", id.label)
    }

    @Test
    fun myntraMerchant_becomesMyntraOrder() {
        val id = PackageIntelligence.infer(null, MerchantId("myntra"))
        assertEquals("Myntra Order", id.label)
        assertEquals("👕", id.emoji)
    }

    @Test
    fun apolloMerchant_becomesPharmacyLabel() {
        val id = PackageIntelligence.infer(null, MerchantId("apollo"))
        assertEquals("Apollo Pharmacy", id.label)
        assertEquals("💊", id.emoji)
    }

    @Test
    fun yourPackagePlaceholder_isReinferred() {
        assertEquals(
            "Blue Dart Shipment",
            PackageIntelligence.displayTitle(
                title = "Your package",
                merchantId = null,
                courierDisplayName = "Blue Dart",
            ),
        )
    }

    @Test
    fun facilityJargon_detected() {
        assertTrue(PackageIntelligence.looksLikeFacilityJargon("Card Processing Center"))
    }

    @Test
    fun runningShoes_becomeShoesKind() {
        val id = PackageIntelligence.infer("Running shoes", MerchantId("amazon"))
        assertEquals(PackageKind.SHOES, id.kind)
        assertEquals("👟", id.emoji)
        assertEquals("Running shoes", PackageIntelligence.displayTitle("Running shoes", MerchantId("amazon")))
    }

    @Test
    fun laptopCase_becomesLaptopKind() {
        val id = PackageIntelligence.infer("Laptop case", null)
        assertEquals(PackageKind.LAPTOP, id.kind)
        assertEquals("💻", id.emoji)
    }

    @Test
    fun phoneTitle_becomesPhoneKind() {
        val id = PackageIntelligence.infer("Phone cover", null)
        assertEquals(PackageKind.PHONE, id.kind)
        assertEquals("📱", id.emoji)
    }
}
