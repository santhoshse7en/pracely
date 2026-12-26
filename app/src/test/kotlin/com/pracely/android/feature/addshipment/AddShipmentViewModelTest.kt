package com.pracely.android.feature.addshipment

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.android.ui.clipboard.ClipboardSuggester
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.courier.stcourier.StCourierCourierProvider
import com.pracely.courier.trackon.TrackonCourierProvider
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.merchant.MerchantId
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    /** 11 digits: could be any of these, certain for none. */
    private val ambiguousRegistry = DefaultCourierRegistry(
        listOf(DelhiveryCourierProvider(), TrackonCourierProvider(), StCourierCourierProvider()),
    )

    private fun viewModel(
        sharedText: String? = null,
        registry: DefaultCourierRegistry = this.registry,
        extractor: ShipmentExtractor = ShipmentExtractor(registry),
    ) = AddShipmentViewModel(
        writeRepository,
        registry,
        extractor,
        ClipboardSuggester(extractor, registry),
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
    fun smallLetters_becomeCapitals_whileTyping_andWhenShared() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("abcd0000000001")
        assertEquals("ABCD0000000001", vm.uiState.value.trackingNumber)

        assertEquals("ABCD0000000001", viewModel(sharedText = "abcd0000000001").uiState.value.trackingNumber)
    }

    @Test
    fun unrecognizedNumber_selectsNoCourier_andIsNeverSavedAsAGuess() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("ZZ-??")

        assertNull(vm.uiState.value.selectedCourierId)
        vm.save()

        assertTrue(writeRepository.added.isEmpty())
        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun ambiguousNumber_offersTheLikelyCouriersWithoutPickingOne() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onTrackingNumberChanged(AMBIGUOUS_NUMBER)

        val state = vm.uiState.value
        assertNull(state.selectedCourierId)
        assertEquals(
            listOf(CourierId.Delhivery, CourierId.Trackon, CourierId.StCourier),
            state.likelyCouriers.map { it.id },
        )
    }

    @Test
    fun ambiguousNumberInAMessage_isNotPickedEither() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onUniversalInput("Your parcel has shipped. Tracking no $AMBIGUOUS_NUMBER")

        val state = vm.uiState.value
        assertEquals(AMBIGUOUS_NUMBER, state.trackingNumber)
        assertNull(state.selectedCourierId)
        assertEquals(3, state.likelyCouriers.size)
    }

    @Test
    fun ambiguousNumberInAMessageNamingTheCourier_selectsThatCourier() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onUniversalInput("Your Trackon parcel has shipped. Tracking no $AMBIGUOUS_NUMBER")
        assertEquals(CourierId.Trackon, vm.uiState.value.selectedCourierId)
    }

    @Test
    fun courierTheUserPicked_isSavedAndNotCalledDetected() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onTrackingNumberChanged(AMBIGUOUS_NUMBER)
        vm.selectCourier(CourierId.Trackon)

        assertFalse(vm.uiState.value.courierDetected)
        vm.save()
        assertEquals(CourierId.Trackon, writeRepository.added.single().second)
    }

    @Test
    fun overridingADetectedCourier_isNoLongerCalledDetected() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onTrackingNumberChanged("123456789012")
        assertTrue(vm.uiState.value.courierDetected)

        vm.selectCourier(CourierId.Trackon)

        assertFalse(vm.uiState.value.courierDetected)
        assertEquals(CourierId.Trackon, vm.uiState.value.selectedCourierId)
    }

    @Test
    fun editingAwayFromADetectedNumber_dropsTheDetectedCourier() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        vm.onTrackingNumberChanged("ZZ")
        assertNull(vm.uiState.value.selectedCourierId)
    }

    @Test
    fun typingMore_keepsTheCourierTheUserPicked_untilTheFieldIsCleared() = runTest {
        val vm = viewModel(registry = ambiguousRegistry)
        vm.onTrackingNumberChanged("ZZ")
        vm.selectCourier(CourierId.Trackon)
        vm.onTrackingNumberChanged("ZZ1")
        assertEquals(CourierId.Trackon, vm.uiState.value.selectedCourierId)

        vm.onTrackingNumberChanged("")
        assertNull(vm.uiState.value.selectedCourierId)
    }

    @Test
    fun validSave_opensDetailWithoutAnArtificialWait() = runTest {
        val vm = viewModel()
        vm.onTrackingNumberChanged("123456789012")
        vm.effects.test {
            vm.save()
            awaitItem()
        }
        assertEquals(0L, currentTime)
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
            "Hi! Your order 1200000001 from Ajio (AWB: 100000000000001) is out for delivery today.",
        )
        val state = vm.uiState.value
        assertEquals("100000000000001", state.trackingNumber)
        assertEquals(MerchantId("ajio"), state.merchant?.id)
        assertEquals("1200000001", state.orderId)
        assertEquals("AJIO order", state.packageName)
        assertEquals("Delhivery", state.selectedCourierName)
        assertNotNull(state.merchant)
    }

    @Test
    fun sharedText_isExtractedOnInit() = runTest {
        val vm = viewModel(
            sharedText = "Nykaa: order NYK-8837 shipped. Tracking no 10000000000001",
        )
        val state = vm.uiState.value
        assertEquals("10000000000001", state.trackingNumber)
        assertEquals(MerchantId("nykaa"), state.merchant?.id)
        assertEquals("NYK-8837", state.orderId)
    }

    @Test
    fun arrivalInAMessage_isSavedWithItsPackage() = runTest {
        val vm = viewModel()
        vm.onUniversalInput(ARRIVING_MESSAGE)
        vm.selectCourier(CourierId.Delhivery)
        val arrival = vm.uiState.value.promisedArrivalEpochMillis
        assertNotNull(arrival)

        vm.save()

        assertEquals(listOf(arrival), writeRepository.addedArrivals)
    }

    @Test
    fun arrivalInAMessage_isDroppedForAnotherNumber() = runTest {
        val vm = viewModel()
        vm.onUniversalInput(ARRIVING_MESSAGE)
        vm.onTrackingNumberChanged("123456789013")
        assertNull(vm.uiState.value.promisedArrivalEpochMillis)
    }

    private companion object {
        const val ARRIVING_MESSAGE = "Your Myntra order, tracking ID 123456789012, will be delivered tomorrow"
        const val AMBIGUOUS_NUMBER = "12345678901"
    }
}
