package com.pracely.android.feature.packages

import app.cash.turbine.test
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.sampleEvent
import com.pracely.android.testing.sampleShipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PackageActionsTest {

    private val readRepository = FakeShipmentReadRepository()
    private val writeRepository = FakeShipmentWriteRepository()
    private val actions = PackageActions(readRepository, writeRepository)

    @Test
    fun delete_canBeUndoneWithItsTimeline() = runTest {
        val detail = ShipmentDetail(sampleShipment("s1", "Shoes"), listOf(sampleEvent("s1")))
        readRepository.detailFlow.value = detail

        actions.undoOffers.test {
            actions.delete(detail.shipment)
            assertEquals(listOf(ShipmentId("s1")), writeRepository.deleted)

            actions.undo(awaitItem())
            assertEquals(listOf(detail), writeRepository.imported)
        }
    }

    @Test
    fun markDelivered_canBeUndoneBackToHowItWas() = runTest {
        val before = sampleShipment("s1", "Shoes")

        actions.undoOffers.test {
            actions.markDelivered(before)
            actions.undo(awaitItem())
        }

        assertEquals(listOf(ShipmentId("s1") to before), writeRepository.unmarkedDelivered)
    }

    @Test
    fun archive_canBeUndoneBackToHowItWas() = runTest {
        val before = sampleShipment("s1", "Shoes")

        actions.undoOffers.test {
            actions.toggleArchived(before)
            actions.undo(awaitItem())
        }

        assertEquals(listOf(ShipmentId("s1") to before), writeRepository.unarchived)
    }

    @Test
    fun markDelivered_thatFailed_offersNoUndo() = runTest {
        writeRepository.markDeliveredResult = Outcome.Failure(DomainError.NotFound("gone"))

        actions.undoOffers.test {
            actions.markDelivered(sampleShipment("s1", "Shoes"))
            expectNoEvents()
        }
    }
}
