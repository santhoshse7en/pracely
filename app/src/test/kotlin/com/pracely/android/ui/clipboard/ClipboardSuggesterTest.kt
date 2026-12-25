package com.pracely.android.ui.clipboard

import com.pracely.courier.bluedart.BlueDartCourierProvider
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.courier.shreemaruti.ShreeMarutiCourierProvider
import com.pracely.domain.extraction.ShipmentExtractor
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardSuggesterTest {

    private val registry = DefaultCourierRegistry(
        listOf(DelhiveryCourierProvider(), BlueDartCourierProvider(mockk()), ShreeMarutiCourierProvider()),
    )
    private val suggester = ClipboardSuggester(ShipmentExtractor(registry), registry)

    @Test
    fun unprompted_offersACertainNumber() {
        val suggestion = suggester.suggestUnprompted(" 123456789012 ")
        assertEquals("Found Delhivery tracking number", suggestion?.label)
        assertEquals("123456789012", suggestion?.trackingNumber?.value)
    }

    @Test
    fun unprompted_offersADeliveryMessage() {
        val text = "Your Nykaa order has been shipped. AWB: 123456789012"
        assertEquals("Found Nykaa delivery", suggester.suggestUnprompted(text)?.label)
    }

    @Test
    fun unprompted_staysQuietForPasswordsCodesAndPhoneNumbers() {
        listOf(
            "helloworld",
            "Tr0ub4dor99",
            "AB12345678",
            "482913",
            "9000000000",
            "Rider is on the way to deliver your order, call 9000000000",
            "Lunch at 1?",
            "",
        ).forEach { assertNull(it, suggester.suggestUnprompted(it)) }
    }

    @Test
    fun onAdd_anythingShapedLikeANumberIsOffered() {
        assertEquals("Found tracking number in clipboard", suggester.suggest("AB12345678")?.label)
        assertNotNull(suggester.suggest("Your Nykaa order has been shipped. AWB: 123456789012"))
        assertNull(suggester.suggest("buy milk"))
    }
}
