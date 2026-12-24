package com.pracely.domain.notification

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendlyNotificationCopyTest {

    @Test
    fun hubArrival_namesPackageAndPlace() {
        val title = FriendlyNotificationCopy.title(
            status = CanonicalStatus.AT_HUB,
            packageEmoji = "🪪",
            packageLabel = "Your passport",
            locationLabel = "Chennai Airport",
        )
        assertEquals("🪪 Your passport reached Chennai Airport.", title)
        val body = FriendlyNotificationCopy.body(
            status = CanonicalStatus.AT_HUB,
            locationLabel = "Chennai Airport",
        )
        assertEquals("Usually one stop before local delivery.", body)
    }

    @Test
    fun outForDelivery_namesPackage() {
        val title = FriendlyNotificationCopy.title(
            status = CanonicalStatus.OUT_FOR_DELIVERY,
            packageEmoji = "👟",
            packageLabel = "Running shoes",
            locationLabel = null,
        )
        assertEquals("👟 Running shoes is out for delivery.", title)
        val body = FriendlyNotificationCopy.body(
            status = CanonicalStatus.OUT_FOR_DELIVERY,
            locationLabel = null,
        )
        assertTrue(body.contains("few hours"))
    }

    @Test
    fun locationLabel_usesFacilityCatalog() {
        assertEquals("Chennai Airport", FriendlyNotificationCopy.locationLabel("Chennai Airport"))
        assertEquals("Delhi Hub", FriendlyNotificationCopy.locationLabel("Delhi Hub"))
    }

    @Test
    fun delivered_readsWarm() {
        val body = FriendlyNotificationCopy.body(
            status = CanonicalStatus.DELIVERED,
            locationLabel = "Home",
        )
        assertTrue(body.contains("set") || body.startsWith("You're"))
    }
}
