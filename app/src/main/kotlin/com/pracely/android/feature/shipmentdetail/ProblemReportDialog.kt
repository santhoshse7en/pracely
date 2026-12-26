package com.pracely.android.feature.shipmentdetail

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pracely.android.BuildConfig
import com.pracely.android.ui.share.emailSupport
import com.pracely.android.ui.share.problemReportDetails
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.domain.model.Shipment

/** Shows exactly what a problem report contains before the user's email app opens with it. */
@Composable
internal fun ProblemReportDialog(
    shipment: Shipment,
    courierName: String,
    onDismiss: () -> Unit,
    onNoEmailApp: () -> Unit,
) {
    val context = LocalContext.current
    val details = problemReportDetails(
        shipment = shipment,
        courierName = courierName,
        appVersion = BuildConfig.VERSION_NAME,
        androidVersion = Build.VERSION.RELEASE,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report a problem") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PracelySpacing.sm),
            ) {
                Text(
                    "Your email app opens with these details. You can add to them, " +
                        "and nothing is sent until you send it.",
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(PracelySpacing.sm),
                    )
                }
                Text("Your tracking number, package name and notes are left out.")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    val opened = emailSupport(
                        context = context,
                        subject = "Problem with $courierName in Pracely",
                        body = "What went wrong?\n\n\n\n$details",
                    )
                    if (!opened) onNoEmailApp()
                },
            ) { Text("Open email") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
