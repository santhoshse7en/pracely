package com.pracely.android.feature.packages

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.android.testing.sampleShipment
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.merchant.ShoppingCategory
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.repository.ShipmentFilter
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PackagesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val readRepository = FakeShipmentReadRepository()

    private fun viewModel() = PackagesViewModel(
        readRepository = readRepository,
        courierRegistry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider())),
        actions = PackageActions(readRepository, FakeShipmentWriteRepository()),
    ).let(mainDispatcherRule::finishAfterTest)

    @Test
    fun search_looksInEveryPackageUnlessAFilterIsChosen() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.setQuery("shoes")
        assertEquals(listOf("delivered-shoes", "archived-shoes"), vm.visibleIds())

        vm.setFilter(ShipmentFilter.ACTIVE)
        assertEquals(emptyList<String>(), vm.visibleIds())
    }

    @Test
    fun clearingFilters_keepsTheSearchAndLooksEverywhere() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.setCategory(ShoppingCategory.entries.first())
        vm.setQuery("shoes")
        assertEquals(emptyList<String>(), vm.visibleIds())

        vm.clearFilters()

        assertEquals(listOf("delivered-shoes", "archived-shoes"), vm.visibleIds())
    }

    @Test
    fun searchResultCount_coversEveryPackageNotOnlyTheLoadedPage() = runTest {
        val shoes = (1..45).map { sampleShipment("shoes-$it", "Shoes") }
        val laptop = sampleShipment("laptop", "Laptop")
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = shoes + laptop
        val vm = viewModel()

        vm.resultCount.test {
            assertEquals(null, awaitItem())
            vm.setQuery("shoes")
            assertEquals(45, awaitItem())
            vm.setQuery("")
            assertEquals(null, awaitItem())
        }
    }

    @Test
    fun search_findsAPackageByItsNote() = runTest {
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] =
            listOf(sampleShipment("a", "Shoes").copy(notes = "Gift for Asha"), sampleShipment("b", "Laptop"))
        val vm = viewModel()
        vm.setQuery("asha")

        assertEquals(listOf("a"), vm.visibleIds())
    }

    @Test
    fun clearingTheSearch_keepsTheChosenFilter() = runTest {
        seedTabs()
        val vm = viewModel()
        vm.setFilter(ShipmentFilter.ACTIVE)
        vm.setQuery("shoes")
        vm.setQuery("")

        assertEquals(listOf("active-laptop"), vm.visibleIds())
    }

    private suspend fun PackagesViewModel.visibleIds(): List<String> =
        shipments.asSnapshot().map { it.id.value }

    private fun seedTabs() {
        val active = sampleShipment("active-laptop", "Laptop")
        val delivered = sampleShipment("delivered-shoes", "Shoes", CanonicalStatus.DELIVERED)
        val archived = sampleShipment("archived-shoes", "Shoes", CanonicalStatus.DELIVERED, archivedAt = 5L)
        readRepository.shipmentsByFilter[ShipmentFilter.ACTIVE] = listOf(active)
        readRepository.shipmentsByFilter[ShipmentFilter.ALL] = listOf(active, delivered, archived)
    }
}
