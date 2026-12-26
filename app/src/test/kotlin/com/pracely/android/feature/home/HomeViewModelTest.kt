package com.pracely.android.feature.home

import app.cash.turbine.test
import com.pracely.android.feature.packages.PackageActions
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.FakeUserPreferencesRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.android.testing.RecordingRefreshCoordinator
import com.pracely.android.testing.sampleShipment
import com.pracely.android.ui.clipboard.ClipboardOffers
import com.pracely.android.ui.clipboard.ClipboardSuggester
import com.pracely.android.ui.clipboard.CopiedItem
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.arrivals.ArrivalGroup
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val readRepository = FakeShipmentReadRepository()
    private val writeRepository = FakeShipmentWriteRepository()

    private val coordinator = RecordingRefreshCoordinator()
    private val registry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider()))

    private val clipboardOffers =
        ClipboardOffers(ClipboardSuggester(ShipmentExtractor(registry), registry), readRepository)

    private fun viewModel() = HomeViewModel(
        readRepository = readRepository,
        writeRepository = writeRepository,
        refreshCoordinator = coordinator,
        courierRegistry = registry,
        reviewPrompter = ReviewPrompter(readRepository, FakeUserPreferencesRepository()),
        clipboardOffers = clipboardOffers,
        actions = PackageActions(readRepository, writeRepository),
    ).let(mainDispatcherRule::finishAfterTest)

    @Test
    fun refresh_withOnlyWebsiteCouriers_doesNotBlameTheConnection() = runTest {
        coordinator.batchResults = listOf(ShipmentId("a") to websiteOnly)
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Message("These packages update on the courier's website"), awaitItem())
        }
    }

    @Test
    fun refresh_whenEveryTrackableCourierFails_reportsIt() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to websiteOnly,
            ShipmentId("b") to RefreshOutcome.Failed(DomainError.Network("offline")),
        )
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Message("Couldn't reach couriers — try again soon"), awaitItem())
        }
    }

    @Test
    fun refresh_whenOnlySomeFail_countsBothAndDoesNotClaimSuccess() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to RefreshOutcome.Unchanged,
            ShipmentId("b") to RefreshOutcome.Updated(statusChanged = true),
            ShipmentId("c") to RefreshOutcome.Unchanged,
            ShipmentId("d") to offline,
            ShipmentId("e") to offline,
        )
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Message("3 updated, 2 failed"), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun refresh_countsSkippedPackagesNextToFailures() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to RefreshOutcome.Skipped,
            ShipmentId("b") to offline,
        )
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Message("1 failed, 1 skipped"), awaitItem())
        }
    }

    @Test
    fun refresh_whenEverythingWasSkipped_doesNotClaimANewRefresh() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to RefreshOutcome.Skipped,
            ShipmentId("b") to websiteOnly,
        )
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Message("Already checked recently — try again in a few minutes"), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun refresh_websiteOnlyPackagesDoNotCountAsFailures() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to RefreshOutcome.Unchanged,
            ShipmentId("b") to websiteOnly,
        )
        val vm = viewModel()

        vm.effects.test {
            vm.refreshAll()
            assertEquals(HomeEffect.Refreshed, awaitItem())
            expectNoEvents()
        }
    }

    private val offline = RefreshOutcome.Failed(DomainError.Network("offline"))

    private val websiteOnly = RefreshOutcome.Failed(DomainError.Unsupported("Opens on their website"))

    @Test
    fun board_leadsWithThePackageThatMattersMost_andListsItOnlyOnce() = runTest {
        val now = System.currentTimeMillis()
        val out = sampleShipment("out", status = CanonicalStatus.OUT_FOR_DELIVERY)
        val moving = sampleShipment("moving")
        val arrived = sampleShipment("arrived", status = CanonicalStatus.DELIVERED)
            .copy(deliveredAtEpochMillis = now)
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = listOf(moving, arrived, out)

        val board = viewModel().board.filterNotNull().first()

        assertEquals(out, board.lead)
        assertEquals(ArrivalGroup.OUT_FOR_DELIVERY, board.leadGroup)
        assertEquals(listOf(moving), board.sections.flatMap { it.shipments })
        assertEquals(2, board.onTheWay)
        assertEquals(listOf(arrived), board.justArrived)
        assertEquals(true, board.hasDelivered)
    }

    @Test
    fun trackCopied_withACertainCourier_goesStraightToThePackage() = runTest {
        val vm = viewModel()
        vm.checkClipboard(copied("123456789012"))

        vm.effects.test {
            vm.trackCopied()
            assertEquals(HomeEffect.OpenPackage("new-id"), awaitItem())
        }

        assertEquals(listOf(TrackingNumber("123456789012") to CourierId.Delhivery), writeRepository.added)
        assertEquals(null, vm.clipboardOffer.value)
    }

    @Test
    fun trackCopied_keepsTheArrivalTheMessagePromises() = runTest {
        val vm = viewModel()
        vm.checkClipboard(copied("Your Myntra order, tracking ID 123456789012, will be delivered tomorrow"))

        vm.trackCopied()

        assertEquals(1, writeRepository.addedArrivals.filterNotNull().size)
    }

    @Test
    fun trackCopied_withoutACertainCourier_asksOnAdd() = runTest {
        val message = "Your Nykaa order has been shipped. AWB: AB12345678"
        val vm = viewModel()
        vm.checkClipboard(copied(message))

        vm.effects.test {
            vm.trackCopied()
            assertEquals(HomeEffect.OpenAdd(message), awaitItem())
        }

        assertEquals(emptyList<Any>(), writeRepository.added)
    }

    @Test
    fun trackCopied_thatFailed_saysWhyAndKeepsTheOffer() = runTest {
        writeRepository.addResult = Outcome.Failure(DomainError.Validation("Couldn't save"))
        val vm = viewModel()
        vm.checkClipboard(copied("123456789012"))

        vm.effects.test {
            vm.trackCopied()
            assertEquals(HomeEffect.Message("Couldn't save"), awaitItem())
        }

        assertEquals("123456789012", vm.clipboardOffer.value?.trackingNumber?.value)
    }

    private fun copied(text: String) = CopiedItem(copiedAtEpochMillis = System.currentTimeMillis()) { text }
}
