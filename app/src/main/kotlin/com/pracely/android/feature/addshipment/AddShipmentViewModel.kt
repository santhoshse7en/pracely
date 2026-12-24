package com.pracely.android.feature.addshipment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.courier.DetectionConfidence
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.merchant.Merchant
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SaveStage {
    NONE,
    CHECKING,
    FOUND,
}

data class AddShipmentUiState(
    val trackingNumber: String = "",
    val packageName: String = "",
    val selectedCourierId: CourierId = CourierId.Delhivery,
    val selectedCourierName: String = "Delhivery",
    val suggestionConfidence: DetectionConfidence = DetectionConfidence.NONE,
    /** Merchant recognized from pasted/shared text (Nykaa, AJIO…). */
    val merchant: Merchant? = null,
    /** Merchant order number recognized from pasted/shared text. */
    val orderId: String? = null,
    val isSaving: Boolean = false,
    val saveStage: SaveStage = SaveStage.NONE,
    val error: String? = null,
)

sealed interface AddShipmentEffect {
    data class NavigateToDetail(val shipmentId: String) : AddShipmentEffect
}

data class CourierOption(
    val id: CourierId,
    val name: String,
)

/**
 * Save is local-only and fast: the first network refresh happens when the detail
 * screen opens (its stale-TTL check always fires for a brand-new shipment), so
 * navigation is never blocked on a courier round trip.
 *
 * Universal input: bare numbers, courier URLs, and shared/pasted delivery
 * messages all run through [ShipmentExtractor]; the user never picks apart a
 * message by hand. No SMS inbox access — only explicit paste/Share.
 */
@HiltViewModel
class AddShipmentViewModel @Inject constructor(
    private val writeRepository: ShipmentWriteRepository,
    private val courierRegistry: CourierRegistry,
    private val extractor: ShipmentExtractor,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddShipmentUiState())
    val uiState: StateFlow<AddShipmentUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AddShipmentEffect>()
    val effects: SharedFlow<AddShipmentEffect> = _effects.asSharedFlow()

    /** Registry order = integration priority; the picker mirrors it. */
    val couriers: List<CourierOption> =
        courierRegistry.all().map { CourierOption(it.id, it.displayName) }

    init {
        _uiState.update { it.copy(selectedCourierName = courierName(it.selectedCourierId)) }
        // Text arriving via the system Share sheet ("Share to Pracely").
        savedStateHandle.get<String>("sharedText")
            ?.takeIf { it.isNotBlank() }
            ?.let(::onUniversalInput)
    }

    fun onTrackingNumberChanged(value: String) {
        if (isRichText(value)) {
            onUniversalInput(value)
            return
        }
        val trimmed = value.trim()
        val detections = courierRegistry.detect(TrackingNumber(trimmed))
        val best = detections.firstOrNull()
        _uiState.update {
            val selected = when {
                best != null && best.confidence == DetectionConfidence.HIGH -> best.courierId
                else -> it.selectedCourierId
            }
            it.copy(
                trackingNumber = value,
                error = null,
                suggestionConfidence = best?.confidence ?: DetectionConfidence.NONE,
                selectedCourierId = selected,
                selectedCourierName = courierName(selected),
            )
        }
    }

    /** Delivery messages, courier URLs, share-sheet text — one entry point for all of it. */
    fun onUniversalInput(text: String) {
        val candidate = extractor.extract(text)
        if (candidate.trackingNumber == null && candidate.isEmpty) {
            // Nothing recognizable: fall back to treating it as a raw number.
            _uiState.update { it.copy(trackingNumber = text.trim()) }
            return
        }
        _uiState.update { state ->
            val selected = candidate.courierId ?: state.selectedCourierId
            state.copy(
                trackingNumber = candidate.trackingNumber?.value ?: state.trackingNumber,
                packageName = state.packageName.ifBlank { candidate.suggestedTitle.orEmpty() },
                merchant = candidate.merchant ?: state.merchant,
                orderId = candidate.orderId ?: state.orderId,
                suggestionConfidence = candidate.courierConfidence,
                selectedCourierId = selected,
                selectedCourierName = courierName(selected),
                error = null,
            )
        }
    }

    /** True when [text] would produce a trackable candidate — used by paste suggestions. */
    fun looksTrackable(text: String): Boolean =
        extractor.extract(text).trackingNumber != null

    /**
     * Smart clipboard cue — prefer merchant/courier names so Paste feels intentional.
     * e.g. "Found Xpressbees tracking number" / "Found Meesho delivery".
     */
    fun clipboardSmartLabel(text: String): String {
        val candidate = extractor.extract(text)
        candidate.merchant?.let { return "Found ${it.displayName} delivery" }
        candidate.courierId?.let { return "Found ${courierName(it)} tracking number" }
        val trimmed = text.trim()
        val best = courierRegistry.detect(TrackingNumber(trimmed)).firstOrNull()
        if (best != null && best.confidence != DetectionConfidence.NONE) {
            return "Found ${courierName(best.courierId)} tracking number"
        }
        return if (trimmed.matches(TRACKING_LIKE)) {
            "Found tracking number in clipboard"
        } else {
            "Tracking details found in clipboard"
        }
    }

    fun onPackageNameChanged(value: String) {
        _uiState.update { it.copy(packageName = value) }
    }

    fun selectCourier(id: CourierId) {
        _uiState.update { it.copy(selectedCourierId = id, selectedCourierName = courierName(id)) }
    }

    fun save() {
        viewModelScope.launch {
            val state = _uiState.value
            val number = TrackingNumber(state.trackingNumber.trim())
            if (number.value.isBlank()) {
                _uiState.update { it.copy(error = "Enter a tracking number") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isSaving = true,
                    saveStage = SaveStage.CHECKING,
                    error = null,
                )
            }
            when (
                val result = writeRepository.addShipment(
                    trackingNumber = number,
                    courierId = state.selectedCourierId,
                    title = state.packageName.trim().ifBlank { null },
                    merchantId = state.merchant?.id,
                    orderId = state.orderId,
                )
            ) {
                is Outcome.Failure -> {
                    _uiState.update {
                        it.copy(isSaving = false, saveStage = SaveStage.NONE, error = result.error.userMessage())
                    }
                }
                is Outcome.Success -> {
                    _uiState.update { it.copy(saveStage = SaveStage.FOUND) }
                    delay(900)
                    _uiState.update { it.copy(isSaving = false, saveStage = SaveStage.NONE) }
                    _effects.emit(AddShipmentEffect.NavigateToDetail(result.value.value))
                }
            }
        }
    }

    private fun courierName(id: CourierId): String =
        courierRegistry.find(id)?.displayName ?: id.value

    private fun isRichText(value: String): Boolean =
        value.contains('\n') || value.contains("://") ||
            (value.length > RICH_TEXT_MIN_LENGTH && value.trim().contains(' '))

    private companion object {
        const val RICH_TEXT_MIN_LENGTH = 24
        val TRACKING_LIKE = Regex("^[A-Za-z0-9]{8,25}$")
    }
}
