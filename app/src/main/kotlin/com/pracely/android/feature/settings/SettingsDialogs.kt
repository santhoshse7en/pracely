package com.pracely.android.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.pracely.android.ui.format.formatClockTime
import com.pracely.android.ui.format.formatLastUpdated
import com.pracely.core.notification.NotificationTopic
import com.pracely.core.ui.component.ToggleRow
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.domain.copy.PrivacyCopy
import com.pracely.domain.copy.PrivacyFact

@Composable
internal fun ChooseUpdatesDialog(
    muted: Set<NotificationTopic>,
    onToggle: (NotificationTopic, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose updates") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                NotificationTopic.entries.forEach { topic ->
                    ToggleRow(
                        title = topic.title,
                        supporting = topic.subtitle,
                        checked = topic !in muted,
                        onToggle = { onToggle(topic, it) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

/** The one place that says what stays on the phone and what leaves it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrivacySheet(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PracelySpacing.screen)
                .padding(bottom = PracelySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(PracelySpacing.md),
        ) {
            Text(
                "What stays and what leaves",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            PrivacyFactRow(Icons.Outlined.PhoneAndroid, PrivacyCopy.STAYS_ON_PHONE)
            PrivacyFactRow(Icons.Outlined.LocalShipping, PrivacyCopy.SENT_TO_COURIERS)
            PrivacyFactRow(Icons.Outlined.Map, PrivacyCopy.SENT_TO_MAP)
            PrivacyFactRow(Icons.Outlined.NoAccounts, PrivacyCopy.NEVER_COLLECTED)
            PrivacyFactRow(Icons.Outlined.Storage, PrivacyCopy.YOUR_CONTROL)
        }
    }
}

@Composable
private fun PrivacyFactRow(icon: ImageVector, fact: PrivacyFact) {
    Row(horizontalArrangement = Arrangement.spacedBy(PracelySpacing.md)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(fact.title, style = MaterialTheme.typography.titleMedium)
            Text(
                fact.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ImportBackupDialog(preview: BackupPreview, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val createdOn = formatLastUpdated(preview.exportedAtEpochMillis)
        ?: formatClockTime(preview.exportedAtEpochMillis)
    val contents = listOfNotNull(
        packageCount(preview.shipmentCount),
        when (preview.favoriteCount) {
            0 -> null
            1 -> "1 favorite"
            else -> "${preview.favoriteCount} favorites"
        },
    ).joinToString(", ")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import this backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs)) {
                Text(contents, style = MaterialTheme.typography.titleMedium)
                if (createdOn != null) Text("Saved $createdOn")
                Text("Packages already on this phone are skipped.")
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Import") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun DeleteAllDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete all data?") },
        text = {
            Text(
                "This permanently removes every package and its journey from this phone. " +
                    "There is no cloud copy, so it can't be undone. Export first to keep a backup.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete everything", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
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
