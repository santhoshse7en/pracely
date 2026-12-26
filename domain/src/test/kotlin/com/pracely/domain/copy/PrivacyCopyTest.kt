package com.pracely.domain.copy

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
}
