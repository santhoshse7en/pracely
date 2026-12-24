package com.pracely.android.feature.addshipment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.android.ui.component.CourierOption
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
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddShipmentUiState(
    val trackingNumber: String = "",
    val packageName: String = "",
    /** Null until a courier is recognized with confidence or the user picks one. */
    val selectedCourierId: CourierId? = null,
    val selectedCourierName: String? = null,
    val courierPickedByUser: Boolean = false,
    /** Couriers whose format fits the number, offered when none is certain. */
    val likelyCouriers: List<CourierOption> = emptyList(),
    val suggestionConfidence: DetectionConfidence = DetectionConfidence.NONE,
    /** Merchant recognized from pasted/shared text (Nykaa, AJIO…). */
    val merchant: Merchant? = null,
    /** Merchant order number recognized from pasted/shared text. */
    val orderId: String? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
) {
    /** We recognized the courier ourselves, as opposed to the user picking it. */
    val courierDetected: Boolean
        get() = selectedCourierId != null && !courierPickedByUser
}

sealed interface AddShipmentEffect {
    data class NavigateToDetail(val shipmentId: String) : AddShipmentEffect
}

/**
 * Save is local-only and fast: the first network refresh happens when the detail
 * screen opens (its stale-TTL check always fires for a brand-new shipment), so
 * navigation is never blocked on a courier round trip.
 *
 * Universal input: bare numbers, courier URLs, and shared/pasted delivery
 * messages all run through [ShipmentExtractor]; the user never picks apart a
 * message by hand. No SMS inbox access — only explicit paste/Share.
 */
@Suppress("TooManyFunctions") // Thin UI-intent handlers plus the detection rules they share.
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
        val best = courierRegistry.detect(TrackingNumber(value.trim())).firstOrNull()
        _uiState.update {
            it.copy(trackingNumber = value, error = null)
                .withDetection(best?.courierId, best?.confidence ?: DetectionConfidence.NONE)
        }
    }

    /** Delivery messages, courier URLs, share-sheet text — one entry point for all of it. */
    fun onUniversalInput(text: String) {
        val candidate = extractor.extract(text)
        if (candidate.trackingNumber == null && candidate.isEmpty) {
            // Nothing recognizable: fall back to treating it as a raw number.
            _uiState.update {
                it.copy(trackingNumber = text.trim()).withDetection(null, DetectionConfidence.NONE)
            }
            return
        }
        _uiState.update { state ->
            state.copy(
                trackingNumber = candidate.trackingNumber?.value ?: state.trackingNumber,
                packageName = state.packageName.ifBlank { candidate.suggestedTitle.orEmpty() },
                merchant = candidate.merchant ?: state.merchant,
                orderId = candidate.orderId ?: state.orderId,
                error = null,
            ).withDetection(candidate.courierId, candidate.courierConfidence)
        }
    }

    /**
     * Only a certain match selects a courier. Otherwise the user's own pick stays, and
     * without one we offer the likely couriers rather than guess.
     */
    private fun AddShipmentUiState.withDetection(
        best: CourierId?,
        confidence: DetectionConfidence,
    ): AddShipmentUiState {
        val certain = best?.takeIf { confidence == DetectionConfidence.HIGH }
        val picked = selectedCourierId?.takeIf { courierPickedByUser && trackingNumber.isNotBlank() }
        val selected = certain ?: picked
        return copy(
            suggestionConfidence = confidence,
            selectedCourierId = selected,
            selectedCourierName = selected?.let(::courierName),
            courierPickedByUser = certain == null && picked != null,
            likelyCouriers = if (certain == null) likelyCouriers(trackingNumber, best) else emptyList(),
        )
    }

    /** [hint] goes first: the message text or merchant pointed at it. */
    private fun likelyCouriers(number: String, hint: CourierId?): List<CourierOption> {
        val matches = courierRegistry.detect(TrackingNumber(number.trim()))
            .filter { it.confidence == DetectionConfidence.MEDIUM }
            .map { it.courierId }
        return (listOfNotNull(hint.takeIf { it in matches }) + matches)
            .distinct()
            .map { CourierOption(it, courierName(it)) }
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
        candidate.courierId
            ?.takeIf { candidate.courierConfidence == DetectionConfidence.HIGH }
            ?.let { return "Found ${courierName(it)} tracking number" }
        val trimmed = text.trim()
        val best = courierRegistry.detect(TrackingNumber(trimmed)).firstOrNull()
        if (best != null && best.confidence == DetectionConfidence.HIGH) {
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
        _uiState.update {
            it.copy(
                selectedCourierId = id,
                selectedCourierName = courierName(id),
                courierPickedByUser = true,
                error = null,
            )
        }
    }

    fun save() {
        viewModelScope.launch {
            val state = _uiState.value
            val number = TrackingNumber(state.trackingNumber.trim())
            if (number.value.isBlank()) {
                _uiState.update { it.copy(error = "Enter a tracking number") }
                return@launch
            }
            val courierId = state.selectedCourierId
            if (courierId == null) {
                _uiState.update { it.copy(error = "Choose the courier for this package") }
                return@launch
            }
            _uiState.update { it.copy(isSaving = true, error = null) }
            when (
                val result = writeRepository.addShipment(
                    trackingNumber = number,
                    courierId = courierId,
                    title = state.packageName.trim().ifBlank { null },
                    merchantId = state.merchant?.id,
                    orderId = state.orderId,
                )
            ) {
                is Outcome.Failure -> {
                    _uiState.update { it.copy(isSaving = false, error = result.error.userMessage()) }
                }
                is Outcome.Success -> {
                    _effects.emit(AddShipmentEffect.NavigateToDetail(result.value.value))
                    _uiState.update { it.copy(isSaving = false) }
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
