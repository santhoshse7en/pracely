package com.pracely.domain.copy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyCopyTest {

    @Test
    fun privacyCopy_namesEveryoneWhoReceivesSomething() {
        val everything = PrivacyCopy.DATA_FLOWS.joinToString(" ") { "${it.title} ${it.detail}" }
        assertTrue(everything.contains("tracking number"))
        assertTrue(everything.contains("courier"))
        assertTrue(everything.contains("OpenFreeMap"))
        assertTrue(everything.contains("IP address"))
    }

    @Test
    fun trustLines_areNonBlank() {
        assertTrue(PrivacyCopy.DETAIL_FOOTER_TRUST.contains("No account"))
        assertEquals("Last refreshed", PrivacyCopy.LAST_REFRESHED)
        assertTrue(PrivacyCopy.PRIVATE_STORED.startsWith("Private"))
    }
}
