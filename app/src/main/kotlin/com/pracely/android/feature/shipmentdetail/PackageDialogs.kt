@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.shipmentdetail

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.pracely.android.ui.component.CourierPickerSheet
import com.pracely.android.ui.component.RenamePackageDialog
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.core.ui.component.shipmentStatusColor

/** At most one of these is open, and it stays open when the phone is turned. */
internal enum class PackageDialog { RENAME, NOTE, COURIER, REPORT, DELETE, MAP }

@Composable
internal fun PackageDialogs(
    open: PackageDialog?,
    facts: PackageFacts,
    viewModel: ShipmentDetailViewModel,
    onDismiss: () -> Unit,
    onNoEmailApp: () -> Unit,
    onGone: () -> Unit,
) {
    val shipment = facts.shipment
    when (open) {
        null -> Unit
        PackageDialog.RENAME -> RenamePackageDialog(
            currentTitle = packageDisplayTitle(shipment, facts.courierName),
            onDismiss = onDismiss,
            onConfirm = {
                viewModel.rename(it.ifBlank { null })
                onDismiss()
            },
        )
        PackageDialog.NOTE -> NoteDialog(
            currentNote = shipment.notes.orEmpty(),
            onDismiss = onDismiss,
            onConfirm = {
                viewModel.updateNotes(it)
                onDismiss()
            },
        )
        PackageDialog.COURIER -> CourierPickerSheet(
            couriers = viewModel.couriers,
            selectedId = shipment.courierId,
            onSelect = {
                onDismiss()
                viewModel.changeCourier(it)
            },
            onDismiss = onDismiss,
        )
        PackageDialog.REPORT -> ProblemReportDialog(shipment, facts.courierName, onDismiss, onNoEmailApp)
        PackageDialog.DELETE -> DeleteDialog(
            onDismiss = onDismiss,
            onConfirm = {
                onDismiss()
                viewModel.deleteShipment(onGone)
            },
        )
        PackageDialog.MAP -> FacilityJourneyMapDialog(
            path = facts.path,
            accent = shipmentStatusColor(shipment.status),
            courierName = facts.courierName,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this package?") },
        text = { Text("Its journey and your note go too. This can't be undone. Archive keeps them.") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
