package com.pracely.android.feature.addshipment

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddShipmentViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val writeRepository = FakeShipmentWriteRepository()
    private val registry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider()))
    private val extractor = ShipmentExtractor(registry)

    private fun viewModel(sharedText: String? = null) = AddShipmentViewModel(
        writeRepository,
        registry,
        extractor,
        SavedStateHandle(sharedText?.let { mapOf("sharedText" to it) } ?: emptyMap()),
    )

    @Test
    fun blankInput_showsValidationError_andNeverWrites() = runTest {
        val vm = viewModel()
        vm.save()
        assertNotNull(vm.uiState.value.error)
        assertTrue(writeRepository.added.isEmpty())
    }

    @Test
    fun digitWaybill_isDetectedAsDelhiveryWithHighConfidence() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        val state = vm.uiState.value
        assertEquals(DetectionConfidence.HIGH, state.suggestionConfidence)
        assertEquals("Delhivery", state.selectedCourierName)
        assertNull(state.error)
    }

    @Test
    fun validSave_persistsAndNavigatesToDetail() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        vm.effects.test {
            vm.save()
            assertEquals(AddShipmentEffect.NavigateToDetail("new-id"), awaitItem())
        }
        assertEquals(1, writeRepository.added.size)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun duplicateTrackingNumber_navigatesToExistingShipment() = runTest {
        writeRepository.addResult = Outcome.Success(ShipmentId("existing-id"))
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        vm.effects.test {
            vm.save()
            assertEquals(AddShipmentEffect.NavigateToDetail("existing-id"), awaitItem())
        }
    }

    @Test
    fun saveFailure_surfacesUserMessage() = runTest {
        writeRepository.addResult = Outcome.Failure(DomainError.Unknown("db full"))
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        vm.save()
        assertNotNull(vm.uiState.value.error)
    }

    @Test
    fun pastedSms_extractsEverythingIntoTheForm() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged(
            "Hi! Your order 1206014103 from Ajio (AWB: 195042583128342) is out for delivery today.",
        )
        val state = vm.uiState.value
        assertEquals("195042583128342", state.trackingNumber)
        assertEquals(MerchantId("ajio"), state.merchant?.id)
        assertEquals("1206014103", state.orderId)
        assertEquals("AJIO order", state.packageName)
        assertEquals("Delhivery", state.selectedCourierName)
        assertNotNull(state.merchant)
    }

    @Test
    fun sharedText_isExtractedOnInit() = runTest {
        val vm = viewModel(
            sharedText = "Nykaa: order NYK-8837 shipped. Tracking no 19504258312834",
        )
        val state = vm.uiState.value
        assertEquals("19504258312834", state.trackingNumber)
        assertEquals(MerchantId("nykaa"), state.merchant?.id)
        assertEquals("NYK-8837", state.orderId)
    }
}
