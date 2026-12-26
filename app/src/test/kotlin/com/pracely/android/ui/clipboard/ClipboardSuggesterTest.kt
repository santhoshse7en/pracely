package com.pracely.android.ui.clipboard

import com.pracely.courier.bluedart.BlueDartCourierProvider
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.gati.GatiCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.courier.shreemaruti.ShreeMarutiCourierProvider
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.model.CourierId
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardSuggesterTest {

    private val registry = DefaultCourierRegistry(
        listOf(
            DelhiveryCourierProvider(),
            BlueDartCourierProvider(mockk()),
            ShreeMarutiCourierProvider(),
            GatiCourierProvider(),
        ),
    )
    private val suggester = ClipboardSuggester(ShipmentExtractor(registry), registry)

    @Test
    fun unprompted_offersACertainNumber() {
        val suggestion = suggester.suggestUnprompted(" 123456789012 ")
        assertEquals("Found Delhivery tracking number", suggestion?.label)
        assertEquals("123456789012", suggestion?.trackingNumber?.value)
    }

    @Test
    fun courier_isNamedOnlyWhenCertain() {
        assertEquals(CourierId.Delhivery, suggester.suggestUnprompted("123456789012")?.courierId)
        assertNull(suggester.suggest("AB12345678")?.courierId)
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
            "+919000000000",
            "919000000000",
            "00919000000000",
            "09000000000",
            "Rider is on the way to deliver your order, call 9000000000",
            "Rider is on the way to deliver your order, call +919000000000",
            "Smile, you are on camera. Call 9000000000",
            "Open navigation, the door code is AB12345678",
            "Lunch at 1?",
            "",
        ).forEach { assertNull(it, suggester.suggestUnprompted(it)) }
    }

    @Test
    fun unprompted_offersAPossibleGovernmentIdOnlyInADeliveryMessage() {
        // A made-up number that passes the ID checksum.
        assertNull(suggester.suggestUnprompted("999999990019"))
        assertEquals(
            "999999990019",
            suggester.suggestUnprompted("Your Nykaa order has been shipped. AWB: 999999990019")
                ?.trackingNumber?.value,
        )
        // One digit off, so it can only be a tracking number.
        assertNotNull(suggester.suggestUnprompted("999999990018"))
    }

    @Test
    fun onAdd_anythingShapedLikeANumberIsOffered() {
        assertEquals("Found tracking number in clipboard", suggester.suggest("AB12345678")?.label)
        assertNotNull(suggester.suggest("Your Nykaa order has been shipped. AWB: 123456789012"))
        assertNull(suggester.suggest("buy milk"))
    }
}
