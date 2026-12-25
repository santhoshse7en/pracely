package com.pracely.android.feature.home

import androidx.lifecycle.viewModelScope
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.FakeUserPreferencesRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.android.testing.RecordingRefreshCoordinator
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingEvent
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentFilter
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = mutableListOf<HomeViewModel>()

    /** Work left on Dispatchers.Default would otherwise come back to Main after the rule has reset it. */
    @After
    fun finishBackgroundWork() = runBlocking {
        viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() }
    }

    private val readRepository = FakeShipmentReadRepository()
    private val writeRepository = FakeShipmentWriteRepository()

    private val coordinator = RecordingRefreshCoordinator()

    private fun viewModel() = HomeViewModel(
        readRepository = readRepository,
        writeRepository = writeRepository,
        refreshCoordinator = coordinator,
        courierRegistry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider())),
        reviewPrompter = ReviewPrompter(readRepository, FakeUserPreferencesRepository()),
    ).also { viewModels += it }

    @Test
    fun search_findsShipmentsOutsideTheSelectedTab() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.setFilter(ShipmentFilter.ACTIVE)
        vm.openSearch()
        vm.setSearchQuery("shoes")

        assertEquals(listOf("delivered-shoes", "archived-shoes"), vm.visibleIds())
    }

    @Test
    fun search_ignoresTheCategoryChipHiddenBehindIt() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.setCategoryFilter(ShoppingCategory.entries.first())
        vm.openSearch()
        vm.setSearchQuery("shoes")

        assertEquals(listOf("delivered-shoes", "archived-shoes"), vm.visibleIds())
    }

    @Test
    fun searchResultCount_coversEveryPackageNotOnlyTheLoadedPage() = runTest {
        val shoes = (1..45).map { shipment("shoes-$it", "Shoes") }
        val laptop = shipment("laptop", "Laptop")
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = shoes + laptop
        val vm = viewModel()

        vm.searchResultCount.test {
            assertEquals(null, awaitItem())
            vm.setSearchQuery("shoes")
            assertEquals(45, awaitItem())
            vm.closeSearch()
            assertEquals(null, awaitItem())
        }
    }

    @Test
    fun search_findsAPackageByItsNote() = runTest {
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] =
            listOf(shipment("a", "Shoes").copy(notes = "Gift for Asha"), shipment("b", "Laptop"))
        val vm = viewModel()
        vm.openSearch()
        vm.setSearchQuery("asha")

        assertEquals(listOf("a"), vm.visibleIds())
    }

    @Test
    fun closingSearch_returnsToTheSelectedTab() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.openSearch()
        vm.setSearchQuery("shoes")
        vm.closeSearch()

        assertEquals(listOf("active-laptop"), vm.visibleIds())
    }

    @Test
    fun delete_canBeUndoneWithItsTimeline() = runTest {
        val detail = ShipmentDetail(shipment("s1", "Shoes"), listOf(event("s1")))
        readRepository.detailFlow.value = detail
        val vm = viewModel()

        vm.undoOffers.test {
            vm.deleteShipment(detail.shipment)
            assertEquals(listOf(ShipmentId("s1")), writeRepository.deleted)

            vm.undo(awaitItem())
            assertEquals(listOf(detail), writeRepository.imported)
        }
    }

    @Test
    fun markDelivered_canBeUndoneBackToHowItWas() = runTest {
        val before = shipment("s1", "Shoes")
        val vm = viewModel()

        vm.undoOffers.test {
            vm.markDelivered(before)
            vm.undo(awaitItem())
        }

        assertEquals(listOf(ShipmentId("s1") to before), writeRepository.unmarkedDelivered)
    }

    @Test
    fun archive_canBeUndoneBackToHowItWas() = runTest {
        val before = shipment("s1", "Shoes")
        val vm = viewModel()

        vm.undoOffers.test {
            vm.archiveShipment(before)
            vm.undo(awaitItem())
        }

        assertEquals(listOf(ShipmentId("s1") to before), writeRepository.unarchived)
    }

    @Test
    fun markDelivered_thatFailed_offersNoUndo() = runTest {
        writeRepository.markDeliveredResult = Outcome.Failure(DomainError.NotFound("gone"))
        val vm = viewModel()

        vm.undoOffers.test {
            vm.markDelivered(shipment("s1", "Shoes"))
            expectNoEvents()
        }
    }

    @Test
    fun refresh_withOnlyWebsiteCouriers_doesNotBlameTheConnection() = runTest {
        coordinator.batchResults = listOf(ShipmentId("a") to websiteOnly)
        val vm = viewModel()

        vm.refreshError.test {
            vm.refreshAll()
            assertEquals("These packages update on the courier's website", awaitItem())
        }
    }

    @Test
    fun refresh_whenEveryTrackableCourierFails_reportsIt() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to websiteOnly,
            ShipmentId("b") to RefreshOutcome.Failed(DomainError.Network("offline")),
        )
        val vm = viewModel()

        vm.refreshError.test {
            vm.refreshAll()
            assertEquals("Couldn't reach couriers — try again soon", awaitItem())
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

        vm.refreshPulse.test {
            vm.refreshError.test {
                vm.refreshAll()
                assertEquals("3 updated, 2 failed", awaitItem())
            }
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

        vm.refreshError.test {
            vm.refreshAll()
            assertEquals("1 failed, 1 skipped", awaitItem())
        }
    }

    @Test
    fun refresh_whenEverythingWasSkipped_doesNotClaimANewRefresh() = runTest {
        coordinator.batchResults = listOf(
            ShipmentId("a") to RefreshOutcome.Skipped,
            ShipmentId("b") to websiteOnly,
        )
        val vm = viewModel()

        vm.refreshPulse.test {
            vm.refreshError.test {
                vm.refreshAll()
                assertEquals("Already checked recently — try again in a few minutes", awaitItem())
            }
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

        vm.refreshError.test {
            vm.refreshPulse.test {
                vm.refreshAll()
                awaitItem()
            }
            expectNoEvents()
        }
    }

    private val offline = RefreshOutcome.Failed(DomainError.Network("offline"))

    private val websiteOnly = RefreshOutcome.Failed(DomainError.Unsupported("Opens on their website"))

    private suspend fun HomeViewModel.visibleIds(): List<String> =
        shipments.asSnapshot().map { it.id.value }

    private fun seedTabs() {
        val active = shipment("active-laptop", "Laptop")
        val delivered = shipment("delivered-shoes", "Shoes", CanonicalStatus.DELIVERED)
        val archived = shipment("archived-shoes", "Shoes", CanonicalStatus.DELIVERED, archivedAt = 5L)
        readRepository.shipmentsByFilter[ShipmentFilter.ACTIVE] = listOf(active)
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = listOf(active, delivered, archived)
    }

    private fun event(shipmentId: String) = TrackingEvent(
        id = "e1",
        shipmentId = ShipmentId(shipmentId),
        eventTimeEpochMillis = 10L,
        receivedAtEpochMillis = 10L,
        status = CanonicalStatus.IN_TRANSIT,
        rawStatus = null,
        description = "In transit",
        location = null,
        sortKey = 0L,
        fingerprint = "fp",
    )

    private fun shipment(
        id: String,
        title: String,
        status: CanonicalStatus = CanonicalStatus.IN_TRANSIT,
        archivedAt: Long? = null,
    ) = Shipment(
        id = ShipmentId(id),
        trackingNumber = TrackingNumber("awb-$id"),
        courierId = CourierId.Delhivery,
        title = title,
        status = status,
        etaEpochMillis = null,
        isFavorite = false,
        notes = null,
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        deliveredAtEpochMillis = null,
        notificationEnabled = true,
        manualDelivered = false,
        archivedAtEpochMillis = archivedAt,
    )
}
