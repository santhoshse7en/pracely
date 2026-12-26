package com.pracely.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingNumberTest {

    @Test
    fun isAlwaysTrimmedAndInCapitals() {
        assertEquals("FMPC0000000001", TrackingNumber(" fmpc0000000001 ").value)
        assertEquals(TrackingNumber("FMPC0000000001"), TrackingNumber("Fmpc0000000001"))
    }
}
