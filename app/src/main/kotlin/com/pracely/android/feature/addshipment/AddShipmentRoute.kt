package com.pracely.android.feature.addshipment

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.ui.component.CourierOption
import com.pracely.android.ui.component.CourierPickerSheet
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.IconText
import com.pracely.core.ui.component.PackageKindAvatar
import com.pracely.domain.intelligence.PackageIntelligence
import com.pracely.domain.merchant.Merchant
import com.pracely.domain.merchant.displayLabel
import com.pracely.domain.model.CourierId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddShipmentRoute(
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: AddShipmentViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current

    var clipboardSuggestion by remember { mutableStateOf<String?>(null) }
    var clipboardLabel by remember { mutableStateOf("Found tracking number in clipboard") }
    var showCourierSheet by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showHowItWorks by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val clip = clipboard.getText()?.text?.trim().orEmpty()
        if (clip.matches(TRACKING_LIKE) || (clip.length > 20 && viewModel.looksTrackable(clip))) {
            clipboardSuggestion = clip
            clipboardLabel = viewModel.clipboardSmartLabel(clip)
        }
    }

    LaunchedEffect(clipboardSuggestion) {
        if (clipboardSuggestion == null) return@LaunchedEffect
        delay(6_000)
        clipboardSuggestion = null
    }

    LaunchedEffect(uiState.packageName) {
        if (uiState.packageName.isNotBlank()) showAdvanced = true
    }

    val detected = uiState.courierDetected
    LaunchedEffect(detected, uiState.selectedCourierId) {
        if (detected && uiState.trackingNumber.isNotBlank()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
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
    val trackPackage = {
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.save()
        }
    }
    val onSaveClick = {
        keyboard?.hide()
        if (uiState.selectedCourierId == null) showCourierSheet = true else trackPackage()
    }

    val trackingBlank = uiState.trackingNumber.isBlank()
    val canTrack = !uiState.isSaving && uiState.trackingNumber.isNotBlank()
    val showReadyCue = canTrack && uiState.selectedCourierId != null &&
        (detected || uiState.merchant != null)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column {
                    Text(
                        text = "Follow a package",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(6.dp))
                    IconText(
                        icon = Icons.Outlined.Lock,
                        text = "Private by default",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Paste a tracking number, link, or share a delivery SMS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(4.dp))

                OutlinedTextField(
                    value = uiState.trackingNumber,
                    onValueChange = viewModel::onTrackingNumberChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tracking number") },
                    placeholder = { Text("Paste tracking number") },
                    shape = MaterialTheme.shapes.large,
                    singleLine = true,
                    isError = uiState.error != null,
                    supportingText = uiState.error?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canTrack) onSaveClick()
                        },
                    ),
                )

                val suggestion = clipboardSuggestion
                AnimatedVisibility(
                    visible = trackingBlank && suggestion != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (suggestion != null) {
                        SlimClipboardBanner(
                            label = clipboardLabel,
                            onPaste = {
                                viewModel.onUniversalInput(suggestion)
                                clipboardSuggestion = null
                            },
                            onDismiss = { clipboardSuggestion = null },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = trackingBlank && suggestion == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    EmptyAddHint()
                }

                AnimatedVisibility(
                    visible = !trackingBlank,
                    enter = fadeIn(tween(220)) + slideInVertically(
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                    ) { it / 6 },
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val courierId = uiState.selectedCourierId
                    if (courierId != null) {
                        CourierDetectionCard(
                            courierId = courierId,
                            courierName = uiState.selectedCourierName.orEmpty(),
                            detected = detected,
                            onChangeClick = { showCourierSheet = true },
                        )
                    } else {
                        UndetectedCourierPrompt(
                            likelyCouriers = uiState.likelyCouriers,
                            onChoose = { showCourierSheet = true },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !trackingBlank && uiState.merchant != null,
                    enter = fadeIn(tween(280, delayMillis = 80)) +
                        slideInVertically(tween(300)) { it / 5 },
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.merchant?.let { MerchantCard(merchant = it, orderId = uiState.orderId) }
                }

                AnimatedVisibility(
                    visible = showReadyCue,
                    enter = fadeIn(tween(220, delayMillis = 120)),
                    exit = fadeOut(),
                ) {
                    DetectionReadyCue(
                        courierDetected = detected,
                        merchantDetected = uiState.merchant != null,
                    )
                }

                Spacer(Modifier.height(4.dp))

                TrackPackageButton(
                    enabled = canTrack,
                    onClick = onSaveClick,
                )

                CompactPrivacyLine()

                ExpandSection(
                    title = "Advanced",
                    subtitle = if (!showAdvanced) "Package name" else null,
                    expanded = showAdvanced,
                    onToggle = { showAdvanced = !showAdvanced },
                ) {
                    val nameExamples = remember {
                        listOf("New phone", "Laptop", "Shoes", "Gift for Mom")
                    }
                    var exampleIndex by remember { mutableIntStateOf(0) }
                    LaunchedEffect(showAdvanced) {
                        if (!showAdvanced) return@LaunchedEffect
                        while (true) {
                            delay(2_800)
                            exampleIndex = (exampleIndex + 1) % nameExamples.size
                        }
                    }
                    OutlinedTextField(
                        value = uiState.packageName,
                        onValueChange = viewModel::onPackageNameChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Package name (optional)") },
                        placeholder = { Text(nameExamples[exampleIndex]) },
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        supportingText = {
                            Text("Name it after what you ordered — easier to spot than a number")
                        },
                    )
                }

                ExpandSection(
                    title = "How it works",
                    subtitle = null,
                    expanded = showHowItWorks,
                    onToggle = { showHowItWorks = !showHowItWorks },
                ) {
                    HowItWorksBody()
                }

                Spacer(Modifier.height(12.dp))
            }
        }

        if (showCourierSheet) {
            CourierPickerSheet(
                couriers = viewModel.couriers,
                selectedId = uiState.selectedCourierId,
                likely = uiState.likelyCouriers,
                onSelect = { id ->
                    viewModel.selectCourier(id)
                    showCourierSheet = false
                },
                onDismiss = { showCourierSheet = false },
            )
        }
    }
}

@Composable
private fun TrackPackageButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(120),
        label = "trackPress",
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .scale(scale),
    ) {
        Text(
            text = "Track package",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.size(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DetectionReadyCue(
    courierDetected: Boolean,
    merchantDetected: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (courierDetected) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(180)) + slideInVertically { it / 3 },
            ) {
                IconText(
                    icon = Icons.Outlined.Check,
                    text = "Courier detected",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (merchantDetected) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(180, delayMillis = 80)) + slideInVertically { it / 3 },
            ) {
                IconText(
                    icon = Icons.Outlined.Check,
                    text = "Merchant detected",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(200, delayMillis = 140)),
        ) {
            Text(
                text = "Ready to track",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun UndetectedCourierPrompt(
    likelyCouriers: List<CourierOption>,
    onChoose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (likelyCouriers.isEmpty()) "Couldn't detect the courier" else "Which courier is it?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = likelyCouriersLine(likelyCouriers),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Choose courier",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun likelyCouriersLine(likely: List<CourierOption>): String {
    val names = likely.map { it.name }
    return when (names.size) {
        0 -> "Choose courier"
        1 -> "Likely ${names[0]}"
        2 -> "Likely ${names[0]} or ${names[1]}"
        else -> "Likely ${names[0]}, ${names[1]} or ${names.size - 2} more"
    }
}

@Composable
private fun EmptyAddHint() {
    val float = rememberInfiniteTransition(label = "emptyFloat")
    val offsetY by float.animateFloat(
        initialValue = 0f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emptyOffset",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .offset(y = offsetY.dp)
                .size(56.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Paste a tracking number",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "or share a delivery SMS to Pracely",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CompactPrivacyLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        IconText(
            icon = Icons.Outlined.Lock,
            text = "Tracking history stays only on this phone.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExpandSection(
    title: String,
    subtitle: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }
            Icon(
                imageVector = if (expanded) {
                    Icons.Filled.KeyboardArrowUp
                } else {
                    Icons.Filled.KeyboardArrowDown
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
        ) {
            content()
        }
    }
}

@Composable
private fun HowItWorksBody() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "• Paste a tracking number or link\n" +
                "• Or Share a delivery message from Messages → Pracely\n" +
                "• Courier, AWB, merchant & order ID — extracted on-device",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "No SMS permission. Your inbox is never scanned.",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SlimClipboardBanner(
    label: String,
    onPaste: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onPaste,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Text("Paste", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Dismiss",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun MerchantCard(
    merchant: Merchant,
    orderId: String?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PackageKindAvatar(kind = PackageIntelligence.kindForCategory(merchant.category), size = 40.dp)
            Spacer(Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = merchant.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = buildString {
                        append(merchant.category.displayLabel())
                        if (orderId != null) append(" · Order $orderId")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CourierDetectionCard(
    courierId: CourierId,
    courierName: String,
    detected: Boolean,
    onChangeClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (detected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CourierLogo(courierId = courierId, size = 44.dp)
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = courierName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (detected) {
                    AnimatedVisibility(
                        visible = true,
                        enter = scaleIn(tween(180)) + fadeIn(),
                    ) {
                        IconText(
                            icon = Icons.Outlined.Check,
                            text = "Auto detected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                } else {
                    Text(
                        text = "Chosen by you",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onChangeClick != null) {
                TextButton(onClick = onChangeClick) {
                    Text("Change")
                }
            }
        }
    }
}

private val TRACKING_LIKE = Regex("^[A-Za-z0-9]{8,25}$")
