package com.pracely.android.feature.settings

import android.Manifest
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.BuildConfig
import com.pracely.android.ui.component.PreferenceToggleRow
import com.pracely.android.ui.format.formatClockTime
import com.pracely.android.ui.format.formatLastUpdated
import com.pracely.android.ui.notification.needsNotificationPermission
import com.pracely.android.ui.notification.openAndroidNotificationSettings
import com.pracely.core.datastore.AutoDeletePolicy
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.ThemeMode
import com.pracely.core.notification.NotificationTopic
import com.pracely.core.notification.SystemNotifications
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.isLargeText
import com.pracely.domain.copy.PrivacyCopy
import com.pracely.domain.copy.PrivacyFact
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
    val lastRefreshedAt by viewModel.lastRefreshedAt.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyStorage by remember { mutableStateOf(false) }
    var showUpdateChoices by remember { mutableStateOf(false) }
    val versionLabel = remember {
        "Version ${BuildConfig.VERSION_NAME.substringBefore("-").ifBlank { "1.0" }}"
    }

    // Only the picked file crosses this screen; the ViewModel does the work, so a
    // rotation while the picker is open can't lose the backup.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? -> uri?.let(viewModel::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> uri?.let(viewModel::openBackup) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbar.showSnackbar(message.text)
        }
    }

    val context = LocalContext.current
    val systemNotifications by viewModel.systemNotifications.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSystemNotifications()
        onPauseOrDispose { }
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshSystemNotifications() }
    LaunchedEffect(viewModel) {
        viewModel.askForNotifications.collect {
            if (needsNotificationPermission(context)) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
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
                DeliveryUpdatesRow(
                    enabled = prefs.notificationsEnabled,
                    system = systemNotifications,
                    onToggle = viewModel::setNotificationsEnabled,
                    onOpenAndroidSettings = { openAndroidNotificationSettings(context) },
                )
                if (prefs.notificationsEnabled) {
                    ActionRow(
                        icon = Icons.Outlined.Tune,
                        title = "Choose updates",
                        subtitle = chosenUpdatesLabel(prefs.mutedNotificationTopics),
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { showUpdateChoices = true },
                    )
                }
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
                lastUpdated = formatLastUpdated(lastRefreshedAt),
                autoDeletePolicy = prefs.autoDeletePolicy,
                onAutoDeleteSelect = viewModel::setAutoDeletePolicy,
                onExportClick = { exportLauncher.launch(backupFileName()) },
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
            lastRefreshedAt = lastRefreshedAt,
            storageUsed = storageUsed,
            onDismiss = { showPrivacyStorage = false },
        )
    }

    if (showUpdateChoices) {
        ChooseUpdatesDialog(
            muted = prefs.mutedNotificationTopics,
            onToggle = viewModel::setNotificationTopicEnabled,
            onDismiss = { showUpdateChoices = false },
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
private fun ChooseUpdatesDialog(
    muted: Set<NotificationTopic>,
    onToggle: (NotificationTopic, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose updates") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NotificationTopic.entries.forEach { topic ->
                    PreferenceToggleRow(
                        title = topic.title,
                        subtitle = topic.subtitle,
                        checked = topic !in muted,
                        onToggle = { onToggle(topic, it) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

private val NotificationTopic.title: String
    get() = when (this) {
        NotificationTopic.PICKED_UP -> "Picked up"
        NotificationTopic.ON_THE_WAY -> "On the way"
        NotificationTopic.OUT_FOR_DELIVERY -> "Out for delivery"
        NotificationTopic.DELIVERED -> "Delivered"
        NotificationTopic.PROBLEMS -> "Problems"
        NotificationTopic.RETURNS -> "Returns"
    }

private val NotificationTopic.subtitle: String
    get() = when (this) {
        NotificationTopic.PICKED_UP -> "The courier has your package"
        NotificationTopic.ON_THE_WAY -> "It reached a new place"
        NotificationTopic.OUT_FOR_DELIVERY -> "It should arrive soon"
        NotificationTopic.DELIVERED -> "It has arrived"
        NotificationTopic.PROBLEMS -> "Delays, missed attempts and changes"
        NotificationTopic.RETURNS -> "It is going back to the sender"
    }

private fun chosenUpdatesLabel(muted: Set<NotificationTopic>): String {
    val total = NotificationTopic.entries.size
    return when (muted.size) {
        0 -> "All updates"
        total -> "None chosen"
        else -> "${total - muted.size} of $total kinds"
    }
}

/** The switch only shows "on" when Android will actually let the notification through. */
@Composable
private fun DeliveryUpdatesRow(
    enabled: Boolean,
    system: SystemNotifications,
    onToggle: (Boolean) -> Unit,
    onOpenAndroidSettings: () -> Unit,
) {
    val blocked = enabled && system == SystemNotifications.BLOCKED
    if (!blocked) {
        PreferenceToggleRow(
            title = "Delivery updates",
            subtitle = "Milestones only — no marketing, ever",
            checked = enabled,
            onToggle = onToggle,
        )
    }
    if (enabled && system != SystemNotifications.ALLOWED) {
        ActionRow(
            icon = Icons.Outlined.NotificationsOff,
            title = if (blocked) "Delivery updates" else "Some updates are blocked",
            subtitle = if (blocked) {
                "Blocked in Android settings. Tap to allow them."
            } else {
                "Part of Pracely's notifications is off in Android settings. Tap to review."
            },
            iconTint = MaterialTheme.colorScheme.error,
            onClick = onOpenAndroidSettings,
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
            LocalStorageFact("No account or cloud copy")
            LocalStorageFact("Couriers only get the tracking number")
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
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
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
                    text = "Your privacy",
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
    lastRefreshedAt: Long?,
    storageUsed: String,
    onDismiss: () -> Unit,
) {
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
                    body = formatLastUpdated(lastRefreshedAt) ?: "Not yet refreshed",
                )
                TrustBlock(
                    title = "Verification",
                    body = if (lastRefreshedAt != null) {
                        "Checked directly with couriers"
                    } else {
                        "Refresh a delivery to verify with the courier"
                    },
                )
                TrustBlock(
                    title = "Storage used",
                    body = storageUsed,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PrivacyDetailRow(Icons.Outlined.PhoneAndroid, PrivacyCopy.STAYS_ON_PHONE)
                PrivacyDetailRow(Icons.Outlined.LocalShipping, PrivacyCopy.SENT_TO_COURIERS)
                PrivacyDetailRow(Icons.Outlined.Map, PrivacyCopy.SENT_TO_MAP)
                PrivacyDetailRow(Icons.Outlined.NoAccounts, PrivacyCopy.NEVER_COLLECTED)
                PrivacyDetailRow(Icons.Outlined.Storage, PrivacyCopy.YOUR_CONTROL)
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
private fun PrivacyDetailRow(icon: ImageVector, fact: PrivacyFact) {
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
                text = fact.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = fact.detail,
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
