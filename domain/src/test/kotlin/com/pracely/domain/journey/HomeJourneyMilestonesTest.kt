package com.pracely.domain.journey

import com.pracely.domain.model.CanonicalStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeJourneyMilestonesTest {

    @Test
    fun delivery_usesFiveMilestones() {
        assertEquals(5, HomeJourneyMilestones.delivery.size)
        assertEquals(JourneyMilestone.Package, HomeJourneyMilestones.delivery.first())
        assertEquals(JourneyMilestone.Home, HomeJourneyMilestones.delivery.last())
    }

    @Test
    fun return_usesReversedMilestones() {
        assertEquals(
            HomeJourneyMilestones.returnJourney,
            HomeJourneyMilestones.milestones(CanonicalStatus.RETURN_IN_PROGRESS),
        )
        assertEquals(JourneyMilestone.Home, HomeJourneyMilestones.returnJourney.first())
        assertEquals(JourneyMilestone.Package, HomeJourneyMilestones.returnJourney.last())
    }

    @Test
    fun outForDelivery_isNearEnd() {
        assertEquals(3, HomeJourneyMilestones.currentIndex(CanonicalStatus.OUT_FOR_DELIVERY))
    }
}
