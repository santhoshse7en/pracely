package com.pracely.android.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.BuildConfig
import com.pracely.android.ui.format.formatClockTime
import com.pracely.android.ui.format.formatLastUpdated
import com.pracely.core.datastore.AutoDeletePolicy
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.ThemeMode
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.isLargeText
import com.pracely.domain.copy.PrivacyCopy
import com.pracely.domain.repository.ShipmentCounts

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val storageUsed by viewModel.storageUsed.collectAsStateWithLifecycle()
    val lastUpdatedAt by viewModel.lastUpdatedAt.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyStorage by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<ExportPayload?>(null) }
    val versionLabel = remember {
        "Version ${BuildConfig.VERSION_NAME.substringBefore("-").ifBlank { "1.0" }}"
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val payload = pendingExport
        pendingExport = null
        if (uri == null || payload == null) return@rememberLauncherForActivityResult
        val wrote = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(payload.json.toByteArray(Charsets.UTF_8))
            } ?: error("Couldn't open destination")
        }
        viewModel.reportUserMessage(
            if (wrote.isSuccess) {
                "Backup saved as ${payload.fileName}"
            } else {
                "Couldn't save backup. Try another location."
            },
        )
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Couldn't read file")
        }.onSuccess { json ->
            viewModel.previewImportJson(json)
        }.onFailure {
            viewModel.reportUserMessage("Couldn't read this backup file.")
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.exportReady.collect { payload ->
            pendingExport = payload
            exportLauncher.launch(payload.fileName)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbar.showSnackbar(message.text)
        }
    }

    val totalShipments = counts.totalShipments()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PrivacyPromiseCard(
                onPrivacyStorageClick = { showPrivacyStorage = true },
            )

            SectionLabel("Notifications")
            SettingsCard {
                PreferenceToggleRow(
                    title = "Delivery updates",
                    subtitle = "Milestones only — no marketing, ever",
                    checked = prefs.notificationsEnabled,
                    onToggle = viewModel::setNotificationsEnabled,
                )
                PreferenceToggleRow(
                    title = "Hide lock screen details",
                    subtitle = "Show \"Shipment update\" instead of package names",
                    checked = prefs.lockScreenNotificationMode == LockScreenNotificationMode.REDACT,
                    onToggle = viewModel::setLockScreenRedaction,
                )
            }

            SectionLabel("Background updates")
            SettingsCard {
                RefreshPolicyRow(
                    selected = prefs.refreshPolicy,
                    onSelect = viewModel::setRefreshPolicy,
                )
            }

            SectionLabel("Appearance")
            SettingsCard {
                ThemeModeRow(
                    selected = prefs.themeMode,
                    onSelect = viewModel::setThemeMode,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                PreferenceToggleRow(
                    title = "Use wallpaper colors",
                    subtitle = "Match your Android wallpaper (Android 12+)",
                    checked = prefs.dynamicColor,
                    onToggle = viewModel::setDynamicColor,
                )
            }

            SectionLabel("Your data")
            YourDataCard(
                totalShipments = totalShipments,
                storageUsed = storageUsed,
                lastUpdated = formatLastUpdated(lastUpdatedAt),
                autoDeletePolicy = prefs.autoDeletePolicy,
                onAutoDeleteSelect = viewModel::setAutoDeletePolicy,
                onExportClick = viewModel::exportTrackingHistory,
                onImportClick = {
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
            )
            DangerZoneCard(onDeleteClick = { showDeleteDialog = true })

            SectionLabel("About Pracely")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAboutClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About Pracely",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPrivacyStorage) {
        PrivacyStorageDialog(
            lastUpdatedAt = lastUpdatedAt,
            storageUsed = storageUsed,
            onDismiss = { showPrivacyStorage = false },
        )
    }

    importPreview?.let { preview ->
        ImportBackupDialog(
            preview = preview,
            onDismiss = viewModel::dismissImportPreview,
            onConfirm = viewModel::confirmImport,
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all data?") },
            text = {
                Text(
                    "This permanently removes every shipment and its timeline from this device. " +
                        "There is no cloud copy to restore from. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllData()
                        showDeleteDialog = false
                    },
                ) {
                    Text("Delete everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun YourDataCard(
    totalShipments: Int,
    storageUsed: String,
    lastUpdated: String?,
    autoDeletePolicy: AutoDeletePolicy,
    onAutoDeleteSelect: (AutoDeletePolicy) -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
) {
    SettingsCard {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = shipmentCountLabel(totalShipments),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Stored locally",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            LocalStorageFact("Never uploaded")
            LocalStorageFact("Not synced")
            LocalStorageFact("Only on this device")
            Spacer(Modifier.height(10.dp))
            Text(
                text = "$storageUsed used",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (lastUpdated != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Updated $lastUpdated",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        AutoDeleteRow(
            selected = autoDeletePolicy,
            onSelect = onAutoDeleteSelect,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ActionRow(
            icon = Icons.Outlined.FileUpload,
            title = "Export data",
            subtitle = "Save a Pracely backup (.json) to Files or Drive",
            iconTint = MaterialTheme.colorScheme.primary,
            onClick = onExportClick,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ActionRow(
            icon = Icons.Outlined.FileDownload,
            title = "Import data",
            subtitle = "Restore shipments from a Pracely backup",
            iconTint = MaterialTheme.colorScheme.primary,
            onClick = onImportClick,
        )
    }
}

@Composable
private fun ImportBackupDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val createdOn = formatLastUpdated(preview.exportedAtEpochMillis)
        ?: formatClockTime(preview.exportedAtEpochMillis)
        ?: "Unknown date"
    val shipmentLine = when (preview.shipmentCount) {
        1 -> "1 shipment"
        else -> "${preview.shipmentCount} shipments"
    }
    val favoriteLine = when (preview.favoriteCount) {
        0 -> null
        1 -> "1 favorite"
        else -> "${preview.favoriteCount} favorites"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This backup contains",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = shipmentLine,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                favoriteLine?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Text(
                    text = "Created on $createdOn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Existing shipments with the same tracking number are skipped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Import") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AutoDeleteRow(
    selected: AutoDeletePolicy,
    onSelect: (AutoDeletePolicy) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = "Auto-delete completed deliveries",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = "Favorites and archived packages are always kept",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OptionPicker(
            options = AutoDeletePolicy.entries,
            selected = selected,
            shortLabel = { it.shortLabel },
            spokenLabel = { it.label },
            onSelect = onSelect,
        )
    }
}

@Composable
private fun DangerZoneCard(onDeleteClick: () -> Unit) {
    val errorColor = MaterialTheme.colorScheme.error
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, errorColor.copy(alpha = 0.35f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDeleteClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = errorColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Delete all data",
                    style = MaterialTheme.typography.bodyLarge,
                    color = errorColor,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Removes every shipment from this device.\nCannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RefreshPolicyRow(
    selected: RefreshPolicy,
    onSelect: (RefreshPolicy) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Background updates",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "Check for updates while you have active deliveries",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OptionPicker(
            options = RefreshPolicy.entries,
            selected = selected,
            shortLabel = { it.shortLabel },
            spokenLabel = { it.label },
            onSelect = onSelect,
        )
    }
}

@Composable
private fun ThemeModeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = "Theme",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = "Choose System to follow Dark / Light when you change it in Android settings",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeModeChip(
                label = "System",
                icon = Icons.Outlined.BrightnessAuto,
                selected = selected == ThemeMode.SYSTEM,
                onClick = { onSelect(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            )
            ThemeModeChip(
                label = "Light",
                icon = Icons.Outlined.LightMode,
                selected = selected == ThemeMode.LIGHT,
                onClick = { onSelect(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeModeChip(
                label = "Dark",
                icon = Icons.Outlined.DarkMode,
                selected = selected == ThemeMode.DARK,
                onClick = { onSelect(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics { role = Role.RadioButton },
        shape = MaterialTheme.shapes.small,
        color = bg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LocalStorageFact(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "✓",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun shipmentCountLabel(count: Int): String = when (count) {
    0 -> "No shipments yet"
    1 -> "1 shipment"
    else -> "$count shipments"
}

private fun ShipmentCounts.totalShipments(): Int = active + completed + archived

@Composable
private fun PrivacyPromiseCard(
    onPrivacyStorageClick: () -> Unit,
) {
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPrivacyStorageClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🔒 Your privacy",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Your delivery history stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrivacyStorageDialog(
    lastUpdatedAt: Long?,
    storageUsed: String,
    onDismiss: () -> Unit,
) {
    val lastRefreshClock = formatClockTime(lastUpdatedAt)
    val lastRefreshFull = formatLastUpdated(lastUpdatedAt)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Your privacy") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TrustBlock(
                    title = "Last refresh",
                    body = lastRefreshClock ?: lastRefreshFull ?: "Not yet refreshed",
                )
                TrustBlock(
                    title = "Verification",
                    body = if (lastUpdatedAt != null) {
                        "Checked directly with couriers"
                    } else {
                        "Refresh a delivery to verify with the courier"
                    },
                )
                TrustBlock(
                    title = PrivacyCopy.STORED_LOCALLY,
                    body = "Tracking history never leaves this phone.",
                )
                TrustBlock(
                    title = "Storage used",
                    body = storageUsed,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PrivacyDetailRow(
                    icon = Icons.Outlined.PhoneAndroid,
                    title = "Local storage",
                    detail = "All history lives on this device.",
                )
                PrivacyDetailRow(
                    icon = Icons.Outlined.NoAccounts,
                    title = "No account",
                    detail = "No sign-up — nothing to create or share.",
                )
                PrivacyDetailRow(
                    icon = Icons.Outlined.CloudOff,
                    title = "No cloud history",
                    detail = "Tracking history stays on this device.",
                )
                PrivacyDetailRow(
                    icon = Icons.Outlined.Lock,
                    title = "Backup excluded",
                    detail = "Excluded from Android cloud backup.",
                )
                PrivacyDetailRow(
                    icon = Icons.Outlined.Security,
                    title = "No third-party trackers",
                    detail = "No analytics, ads SDKs, or fingerprinting.",
                )
                PrivacyDetailRow(
                    icon = Icons.Outlined.Storage,
                    title = "Your control",
                    detail = "Export or delete everything anytime.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got it") }
        },
    )
}

@Composable
private fun TrustBlock(title: String, body: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrivacyDetailRow(
    icon: ImageVector,
    title: String,
    detail: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .padding(top = 4.dp, start = 4.dp)
            .semantics { heading() },
    )
}

/** One choice from a few: segments normally, wrapping chips once large text stops fitting. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionPicker(
    options: List<T>,
    selected: T,
    shortLabel: (T) -> String,
    spokenLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val label: @Composable (T) -> Unit = { option ->
        // TalkBack reads "15m" as fifteen metres.
        Text(
            text = shortLabel(option),
            modifier = Modifier.semantics { contentDescription = spokenLabel(option) },
        )
    }
    if (isLargeText()) {
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { label(option) },
                    modifier = Modifier
                        .heightIn(min = PracelySpacing.touchTarget)
                        .semantics { role = Role.RadioButton },
                )
            }
        }
    } else {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    onClick = { onSelect(option) },
                    selected = option == selected,
                ) {
                    label(option)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

/** Pixel-style preference row: tap anywhere to toggle; shows On/Off with chevron. */
@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (checked) "On" else "Off",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            // The row already announces its switch state.
            modifier = Modifier.clearAndSetSemantics { },
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
