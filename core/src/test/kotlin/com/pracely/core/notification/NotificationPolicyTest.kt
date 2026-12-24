package com.pracely.core.notification

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPolicyTest {
    private val policy = NotificationPolicy()

    @Test
    fun notifiesOnMilestones() {
        assertTrue(policy.shouldNotify(CanonicalStatus.IN_TRANSIT, CanonicalStatus.OUT_FOR_DELIVERY))
        assertTrue(policy.shouldNotify(CanonicalStatus.OUT_FOR_DELIVERY, CanonicalStatus.DELIVERED))
        assertTrue(policy.shouldNotify(CanonicalStatus.IN_TRANSIT, CanonicalStatus.FAILED))
        assertTrue(policy.shouldNotify(CanonicalStatus.UNKNOWN, CanonicalStatus.PICKED_UP))
    }

    @Test
    fun staysQuietForNoiseWithoutLocation() {
        // Hub hops without a known place stay quiet.
        assertFalse(policy.shouldNotify(CanonicalStatus.PICKED_UP, CanonicalStatus.IN_TRANSIT))
        assertFalse(policy.shouldNotify(CanonicalStatus.IN_TRANSIT, CanonicalStatus.AT_HUB))
        assertFalse(policy.shouldNotify(CanonicalStatus.UNKNOWN, CanonicalStatus.CREATED))
    }

    @Test
    fun notifiesHubArrivalWhenLocationKnown() {
        assertTrue(
            policy.shouldNotify(
                previous = CanonicalStatus.IN_TRANSIT,
                next = CanonicalStatus.AT_HUB,
                hasLocation = true,
            ),
        )
        assertTrue(
            policy.shouldNotify(
                previous = CanonicalStatus.PICKED_UP,
                next = CanonicalStatus.IN_TRANSIT,
                hasLocation = true,
            ),
        )
    }

    @Test
    fun neverNotifiesWithoutATransition() {
        CanonicalStatus.entries.forEach { status ->
            assertFalse(policy.shouldNotify(status, status))
            assertFalse(policy.shouldNotify(status, status, hasLocation = true))
        }
    }
}
