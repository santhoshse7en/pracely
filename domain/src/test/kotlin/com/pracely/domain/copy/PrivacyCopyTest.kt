package com.pracely.domain.copy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyCopyTest {

    @Test
    fun trustLines_areNonBlank() {
        assertTrue(PrivacyCopy.STORED_LOCALLY.isNotBlank())
        assertTrue(PrivacyCopy.DETAIL_FOOTER_TRUST.contains("No account"))
        assertEquals("✓ Last refreshed", PrivacyCopy.LAST_REFRESHED)
        assertTrue(PrivacyCopy.PRIVATE_STORED.startsWith("Private"))
    }
}
