@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.shipmentdetail

import android.content.ClipData
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import com.pracely.android.ui.notification.openAndroidNotificationSettings
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.component.Rule
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.component.ToggleRow
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.domain.model.Shipment
import kotlinx.coroutines.launch

internal data class PackageRowActions(
    val onMarkDelivered: () -> Unit,
    val onUnmarkDelivered: () -> Unit,
    val onEditNote: () -> Unit,
    val onNotificationsToggle: (Boolean) -> Unit,
    val onCopied: () -> Unit,
)

/** What the user can use, set or say about this one package. */
@Composable
internal fun PackageRows(facts: PackageFacts, notificationBlock: NotificationBlock, actions: PackageRowActions) {
    val shipment = facts.shipment
    Column(Modifier.padding(horizontal = PracelySpacing.screen)) {
        SectionHeading("This package")
        if (shouldOfferMarkDelivered(shipment, facts.websiteOnly)) {
            Rule()
            ActionRow(
                "It has arrived",
                actions.onMarkDelivered,
                supporting = "Mark it delivered yourself",
                icon = Icons.Outlined.CheckCircle,
            )
        }
        if (facts.canUnmarkDelivered) {
            Rule()
            ActionRow(
                "Not delivered yet",
                actions.onUnmarkDelivered,
                supporting = "You marked this one delivered",
                icon = Icons.Outlined.Restore,
            )
        }
        if (canStillNotify(shipment, facts.websiteOnly)) {
            Rule()
            NotifyRow(shipment, notificationBlock, actions.onNotificationsToggle)
        }
        Rule()
        ActionRow(
            if (shipment.notes == null) "Add a note" else "Note",
            actions.onEditNote,
            supporting = shipment.notes ?: "Stays on this phone. Search finds it too.",
            icon = Icons.Outlined.EditNote,
        )
        Rule()
        NumberRow(shipment, actions.onCopied)
        // The notice above already offers it when the website is the only source.
        facts.websiteUrl?.takeIf {
            PackageNotice.ONLY_ON_WEBSITE !in facts.notices() && !facts.websiteHasNothing
        }?.let { WebsiteRow(facts.courierName, it) }
    }
}

@Composable
private fun NumberRow(shipment: Shipment, onCopied: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val number = shipment.trackingNumber.value
    ActionRow(
        number,
        onClick = {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Tracking number", number)))
                onCopied()
            }
        },
        supporting = listOfNotNull(
            "Tap to copy the tracking number",
            shipment.orderId?.let { "Order $it" },
            shipment.previousTrackingNumber?.let { "Was ${it.value}" },
        ).joinToString(" · "),
        icon = Icons.Outlined.ContentCopy,
    )
}

@Composable
private fun WebsiteRow(courierName: String, url: String) {
    val context = LocalContext.current
    Rule()
    ActionRow(
        "Open $courierName's website",
        onClick = { PracelyBrowser.openUrl(context, url) },
        icon = Icons.AutoMirrored.Outlined.OpenInNew,
    )
}

/** Pracely only checks unfinished packages, and never those that update on the courier's website. */
internal fun canStillNotify(shipment: Shipment, websiteOnly: Boolean): Boolean =
    !websiteOnly &&
        !shipment.status.isTerminal &&
        !shipment.manualDelivered &&
        shipment.archivedAtEpochMillis == null

/** Blocked by Android, the row leads to the only place that can unblock it. */
@Composable
private fun NotifyRow(shipment: Shipment, block: NotificationBlock, onToggle: (Boolean) -> Unit) {
    if (block == NotificationBlock.BLOCKED_BY_ANDROID) {
        val context = LocalContext.current
        ActionRow(
            title = "Notify me",
            onClick = { openAndroidNotificationSettings(context) },
            supporting = "Blocked in Android settings. Tap to allow.",
            icon = Icons.Outlined.NotificationsOff,
            opensMore = true,
        )
        return
    }
    val offInSettings = block == NotificationBlock.OFF_IN_SETTINGS
    ToggleRow(
        title = "Notify me",
        supporting = if (offInSettings) "Delivery updates are off in Settings" else "At each milestone",
        checked = shipment.notificationEnabled && !offInSettings,
        enabled = !offInSettings,
        onToggle = onToggle,
        icon = Icons.Outlined.NotificationsNone,
    )
}
