package com.pracely.android.feature.shipmentdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.pracely.android.ui.component.PreferenceToggleRow
import com.pracely.domain.model.Shipment
import com.pracely.domain.repository.ShipmentWriteRepository
import kotlinx.coroutines.delay

/** What the user sets for this one package: their note, and whether it may notify them. */
@Composable
internal fun PackagePreferencesCard(
    shipment: Shipment,
    websiteOnly: Boolean,
    notificationBlock: NotificationBlock,
    onEditNote: () -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            NoteRow(note = shipment.notes, onClick = onEditNote)
            if (canStillNotify(shipment, websiteOnly)) {
                PreferenceToggleRow(
                    title = "Notify me about this package",
                    subtitle = when (notificationBlock) {
                        NotificationBlock.NONE -> "Milestones only"
                        NotificationBlock.OFF_IN_SETTINGS -> "Delivery updates are off in Settings"
                        NotificationBlock.BLOCKED_BY_ANDROID -> "Blocked in Android settings"
                    },
                    checked = shipment.notificationEnabled && notificationBlock == NotificationBlock.NONE,
                    enabled = notificationBlock == NotificationBlock.NONE,
                    onToggle = onNotificationsToggle,
                )
            }
        }
    }
}

/** Pracely only checks unfinished packages, and never those that update on the courier's website. */
internal fun canStillNotify(shipment: Shipment, websiteOnly: Boolean): Boolean =
    !websiteOnly &&
        !shipment.status.isTerminal &&
        !shipment.manualDelivered &&
        shipment.archivedAtEpochMillis == null

@Composable
private fun NoteRow(note: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = if (note == null) "Add a note" else "Edit note",
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (note == null) "Add a note" else "Note",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = note ?: "Stays on your phone. Search finds it too.",
                style = if (note == null) {
                    MaterialTheme.typography.bodySmall
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun NoteDialog(
    currentNote: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    // Survives rotation: a note can be long enough to hurt when it is lost.
    // Opens with the cursor after the current note, so typing adds to it.
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(currentNote, TextRange(currentNote.length)))
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        focusRequester.requestFocus()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note for this package") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    value = it.copy(text = it.text.take(ShipmentWriteRepository.MAX_NOTES_LENGTH))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                label = { Text("Note") },
                placeholder = { Text("e.g. Leave it with the neighbour") },
                minLines = 3,
                maxLines = 8,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.text.trim()) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
