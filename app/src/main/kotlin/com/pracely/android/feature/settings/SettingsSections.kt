package com.pracely.android.feature.settings

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.ui.notification.openAndroidNotificationSettings
import com.pracely.core.datastore.AutoDeletePolicy
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.ThemeMode
import com.pracely.core.notification.NotificationTopic
import com.pracely.core.notification.SystemNotifications
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.component.ChoiceGroup
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.component.ToggleRow
import com.pracely.core.ui.theme.PracelySpacing

/** What Pracely tells you, and how often it looks. */
@Composable
internal fun UpdateSettings(viewModel: SettingsViewModel, onChooseUpdates: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val system by viewModel.systemNotifications.collectAsStateWithLifecycle()
    val context = LocalContext.current

    SectionHeading("Updates", top = PracelySpacing.xs)
    DeliveryUpdatesRow(
        enabled = prefs.notificationsEnabled,
        system = system,
        onToggle = viewModel::setNotificationsEnabled,
        onOpenAndroidSettings = { openAndroidNotificationSettings(context) },
    )
    if (prefs.notificationsEnabled) {
        ActionRow(
            title = "Choose updates",
            supporting = chosenUpdatesLabel(prefs.mutedNotificationTopics),
            opensMore = true,
            onClick = onChooseUpdates,
        )
    }
    ToggleRow(
        title = "Hide lock screen details",
        supporting = "Shows \"Package update\" instead of package names",
        checked = prefs.lockScreenNotificationMode == LockScreenNotificationMode.REDACT,
        onToggle = viewModel::setLockScreenRedaction,
    )
    ChoiceGroup(
        title = "Check for updates",
        supporting = if (prefs.refreshPolicy == RefreshPolicy.MANUAL) {
            "Only when you pull down or tap refresh"
        } else {
            "In the background, while something is on its way"
        },
        options = RefreshPolicy.entries,
        selected = prefs.refreshPolicy,
        label = { it.label },
        onSelect = viewModel::setRefreshPolicy,
    )
}

@Composable
internal fun AppearanceSettings(viewModel: SettingsViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    SectionHeading("Appearance")
    ChoiceGroup(
        title = "Theme",
        options = ThemeMode.entries,
        selected = prefs.themeMode,
        label = { it.label },
        onSelect = viewModel::setThemeMode,
    )
    val canUseWallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ToggleRow(
        title = "Use wallpaper colors",
        supporting = if (canUseWallpaper) "Match your Android wallpaper" else "Needs Android 12 or newer",
        checked = canUseWallpaper && prefs.dynamicColor,
        onToggle = viewModel::setDynamicColor,
        enabled = canUseWallpaper,
    )
}

/** What is kept, how to take it with you and how to get rid of it. */
@Composable
internal fun DataSettings(viewModel: SettingsViewModel, onPrivacy: () -> Unit, onDeleteAll: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val storageUsed by viewModel.storageUsed.collectAsStateWithLifecycle()
    val total = counts.active + counts.completed + counts.archived
    // Only the picked file crosses this screen; the view model does the work, so a
    // rotation while the picker is open can't lose the backup.
    val saveBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? -> uri?.let(viewModel::exportBackup) }
    val openBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> uri?.let(viewModel::openBackup) }

    SectionHeading("Your data")
    ActionRow(
        title = "On this phone only",
        supporting = "${packageCount(total)}, $storageUsed. See what stays and what leaves.",
        opensMore = true,
        onClick = onPrivacy,
    )
    ChoiceGroup(
        title = "Delete finished deliveries after",
        supporting = "Favorites and archived packages are always kept",
        options = AutoDeletePolicy.entries,
        selected = prefs.autoDeletePolicy,
        label = { it.label },
        onSelect = viewModel::setAutoDeletePolicy,
    )
    ActionRow(
        title = "Export data",
        supporting = if (total == 0) "Nothing to export yet" else "Save a backup to Files or Drive",
        enabled = total > 0,
        onClick = { saveBackup.launch(backupFileName()) },
    )
    ActionRow(
        title = "Import data",
        supporting = "Restore packages from a Pracely backup",
        onClick = { openBackup.launch(arrayOf("application/json", "text/*", "*/*")) },
    )
    ActionRow(
        title = "Delete all data",
        supporting = if (total == 0) "Nothing stored" else "Removes every package from this phone",
        tint = if (total == 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
        enabled = total > 0,
        onClick = onDeleteAll,
    )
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
        ToggleRow(
            title = "Delivery updates",
            supporting = "Milestones only, never marketing",
            checked = enabled,
            onToggle = onToggle,
        )
    }
    if (enabled && system != SystemNotifications.ALLOWED) {
        ActionRow(
            title = if (blocked) "Delivery updates" else "Some updates are blocked",
            supporting = if (blocked) {
                "Blocked in Android settings. Tap to allow them."
            } else {
                "Part of Pracely's notifications is off in Android settings. Tap to review."
            },
            icon = Icons.Outlined.NotificationsOff,
            tint = MaterialTheme.colorScheme.error,
            opensMore = true,
            onClick = onOpenAndroidSettings,
        )
    }
}

private fun chosenUpdatesLabel(muted: Set<NotificationTopic>): String {
    val total = NotificationTopic.entries.size
    return when (muted.size) {
        0 -> "All updates"
        total -> "None chosen"
        else -> "${total - muted.size} of $total kinds"
    }
}

internal fun packageCount(count: Int): String = when (count) {
    0 -> "No packages yet"
    1 -> "1 package"
    else -> "$count packages"
}

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "Same as phone"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }
