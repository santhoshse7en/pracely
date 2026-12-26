package com.pracely.android.feature.addshipment

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.ui.clipboard.ClipboardSuggestion
import com.pracely.android.ui.component.CourierPickerSheet
import com.pracely.android.ui.notification.needsNotificationPermission
import com.pracely.core.ui.component.Board
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.Dock
import com.pracely.core.ui.component.MainButton
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.theme.PracelyMotion
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.core.ui.theme.withEvenFigures
import com.pracely.domain.copy.ArrivalCopy
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import kotlinx.coroutines.flow.collectLatest

/** Paste a number, see whose it is, track it. Naming the package is optional and never in the way. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddShipmentRoute(
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: AddShipmentViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    var courierSheet by rememberSaveable { mutableStateOf<CourierSheet?>(null) }

    LaunchedEffect(uiState.selectedCourierId, uiState.courierDetected) {
        if (uiState.courierDetected) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is AddShipmentEffect.NavigateToDetail -> onSaved(effect.shipmentId)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.save() }
    val save = {
        if (needsNotificationPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.save()
        }
    }
    val canTrack = uiState.trackingNumber.isNotBlank() && !uiState.isSaving
    val onTrack = {
        keyboard?.hide()
        if (uiState.selectedCourierId == null) courierSheet = CourierSheet.TO_TRACK else save()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Track a package") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = { Dock { MainButton("Track package", onTrack, enabled = canTrack) } },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            ReadableColumn(Modifier.padding(vertical = PracelySpacing.xs)) {
                Column(verticalArrangement = Arrangement.spacedBy(PracelySpacing.md)) {
                    NumberBoard(
                        uiState = uiState,
                        suggest = viewModel::clipboardSuggestion,
                        onNumber = viewModel::onTrackingNumberChanged,
                        onPaste = { viewModel.onUniversalInput(it.text) },
                        onCourier = viewModel::selectCourier,
                        onAllCouriers = {
                            keyboard?.hide()
                            courierSheet = CourierSheet.TO_CHOOSE
                        },
                        onDone = { if (canTrack) onTrack() },
                        modifier = Modifier.padding(horizontal = PracelySpacing.md),
                    )
                    PackageNameField(uiState, viewModel::onPackageNameChanged)
                    Text(
                        "Only the tracking number is sent, to the courier.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = PracelySpacing.screen),
                    )
                }
            }
        }
    }

    courierSheet?.let { sheet ->
        CourierPickerSheet(
            couriers = viewModel.couriers,
            selectedId = uiState.selectedCourierId,
            likely = uiState.likelyCouriers,
            onSelect = { id ->
                viewModel.selectCourier(id)
                courierSheet = null
                // They had already pressed Track; the courier was the only thing missing.
                if (sheet == CourierSheet.TO_TRACK) save()
            },
            onDismiss = { courierSheet = null },
        )
    }
}

private enum class CourierSheet { TO_CHOOSE, TO_TRACK }

@Composable
private fun NumberBoard(
    uiState: AddShipmentUiState,
    suggest: (String) -> ClipboardSuggestion?,
    onNumber: (String) -> Unit,
    onPaste: (ClipboardSuggestion) -> Unit,
    onCourier: (CourierId) -> Unit,
    onAllCouriers: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val focus = remember { FocusRequester() }
    var copied by remember { mutableStateOf<ClipboardSuggestion?>(null) }
    val isEmpty = uiState.trackingNumber.isBlank()
    LaunchedEffect(Unit) {
        if (!isEmpty) return@LaunchedEffect
        copied = clipboard.getText()?.text?.let(suggest)
        // With something to paste, a keyboard would only cover it.
        if (copied == null) focus.requestFocus()
    }

    Board(modifier) {
        OutlinedTextField(
            value = uiState.trackingNumber,
            onValueChange = onNumber,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
            label = { Text("Tracking number") },
            textStyle = MaterialTheme.typography.titleLarge.withEvenFigures(),
            singleLine = true,
            isError = uiState.error != null,
            supportingText = uiState.error?.let { { Text(it) } },
            trailingIcon = if (isEmpty) {
                null
            } else {
                {
                    IconButton(onClick = { onNumber("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear tracking number")
                    }
                }
            },
            shape = MaterialTheme.shapes.medium,
            colors = boardFieldColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
        )
        val offer = copied
        when {
            isEmpty && offer != null -> PasteOffer(offer) {
                onPaste(offer)
                copied = null
            }
            isEmpty -> Text(
                "A courier link or a whole delivery message works too. From another app, share it to Pracely.",
                style = MaterialTheme.typography.bodyMedium,
                color = PracelyThemeTokens.board.quiet,
            )
            else -> CourierLine(uiState, onCourier, onAllCouriers)
        }
        AnimatedVisibility(
            visible = !isEmpty && (uiState.merchant != null || uiState.promisedArrivalEpochMillis != null),
            enter = fadeIn(PracelyMotion.effects()) + expandVertically(PracelyMotion.spatial()),
            exit = fadeOut(PracelyMotion.effects()) + shrinkVertically(PracelyMotion.spatial()),
        ) {
            Text(
                listOfNotNull(
                    uiState.merchant?.displayName?.let { "From $it" },
                    uiState.orderId?.let { "Order $it" },
                    ArrivalCopy.forShipment(CanonicalStatus.UNKNOWN, uiState.promisedArrivalEpochMillis)?.sentence,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = PracelyThemeTokens.board.quiet,
            )
        }
    }
}

@Composable
private fun PasteOffer(offer: ClipboardSuggestion, onPaste: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs)) {
        Text(offer.label, style = MaterialTheme.typography.bodyLarge)
        Button(
            onClick = onPaste,
            colors = ButtonDefaults.buttonColors(
                containerColor = PracelyThemeTokens.board.ink,
                contentColor = PracelyThemeTokens.board.surface,
            ),
        ) {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, Modifier.padding(end = PracelySpacing.xs))
            Text("Paste it")
        }
    }
}

/** The courier when one is certain or chosen; otherwise the likely ones, one tap each. */
@Composable
private fun CourierLine(
    uiState: AddShipmentUiState,
    onCourier: (CourierId) -> Unit,
    onAllCouriers: () -> Unit,
) {
    val boardButton = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current)
    val courierId = uiState.selectedCourierId
    if (courierId != null) {
        Row(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PracelySpacing.sm),
        ) {
            CourierLogo(courierId = courierId, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(uiState.selectedCourierName.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (uiState.courierDetected) "Recognized from the number" else "Chosen by you",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PracelyThemeTokens.board.quiet,
                )
            }
            TextButton(onClick = onAllCouriers, colors = boardButton) { Text("Change") }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs)) {
        Text("Which courier is it?", style = MaterialTheme.typography.titleMedium.inPhoneFont())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs)) {
            uiState.likelyCouriers.take(MAX_LIKELY).forEach { courier ->
                OutlinedButton(onClick = { onCourier(courier.id) }, colors = boardButton) { Text(courier.name) }
            }
            TextButton(onClick = onAllCouriers, colors = boardButton) {
                Text(if (uiState.likelyCouriers.isEmpty()) "Choose courier" else "Another courier")
            }
        }
    }
}

@Composable
private fun PackageNameField(uiState: AddShipmentUiState, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = uiState.packageName,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PracelySpacing.screen),
        label = { Text("What's inside? (optional)") },
        placeholder = { Text("Running shoes") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
private fun boardFieldColors(): TextFieldColors {
    val board = PracelyThemeTokens.board
    val error = board.status.failed
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = board.ink,
        unfocusedTextColor = board.ink,
        errorTextColor = board.ink,
        cursorColor = board.ink,
        errorCursorColor = board.ink,
        focusedBorderColor = board.ink,
        unfocusedBorderColor = board.quiet,
        errorBorderColor = error,
        focusedLabelColor = board.ink,
        unfocusedLabelColor = board.quiet,
        errorLabelColor = error,
        errorSupportingTextColor = error,
        focusedTrailingIconColor = board.ink,
        unfocusedTrailingIconColor = board.ink,
        errorTrailingIconColor = board.ink,
    )
}

private const val MAX_LIKELY = 4
