package com.pracely.android.feature.packages

import com.pracely.android.testing.sampleShipment
import com.pracely.android.ui.share.packageStatusText
import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PackageStatusLineTest {

    private val new = sampleShipment("a", status = CanonicalStatus.UNKNOWN)

    @Test
    fun beforeAnyStatus_saysWhereToTrackOrWhatItWaitsFor() {
        assertEquals("Track on Xpressbees's website", packageStatusLine(new, "Xpressbees", websiteOnly = true))
        assertEquals("Waiting for Ekart's first update", packageStatusLine(new, "Ekart", websiteOnly = false))
    }

    @Test
    fun theBoardSaysTheSameOnce() {
        val words = packageHeadline(new, "Xpressbees", websiteOnly = true)

        assertEquals("Track on Xpressbees's website", words.headline)
        assertEquals("Xpressbees", packageBoardLine(new, words.headline, "Xpressbees", websiteOnly = true))
    }

    @Test
    fun aKnownStatusWinsOverTheWebsite() {
        val moving = new.copy(status = CanonicalStatus.OUT_FOR_DELIVERY)
        val arrived = new.copy(manualDelivered = true)
        val seen = new.copy(lastKnownLocation = "Pune")

        assertEquals("Out for delivery", packageStatusLine(moving, "Xpressbees", websiteOnly = true))
        assertEquals("Delivered", packageStatusLine(arrived, "Xpressbees", websiteOnly = true))
        assertEquals("Near Pune", packageStatusLine(seen, "Xpressbees", websiteOnly = true))
    }

    @Test
    fun sharing_leavesOutAStatusNobodyKnows() {
        assertEquals("Shoes — via Ekart", packageStatusText(new, "Ekart"))
    }
}
