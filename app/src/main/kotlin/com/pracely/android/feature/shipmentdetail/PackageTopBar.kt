@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.shipmentdetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.android.ui.share.packageTimelineText
import com.pracely.android.ui.share.shareText
import com.pracely.core.ui.theme.PracelyMotion

internal data class PackageMenuActions(
    val onBack: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onRename: () -> Unit,
    val onArchive: () -> Unit,
    val onRestore: () -> Unit,
    val onChangeCourier: () -> Unit,
    val onReport: () -> Unit,
    val onDelete: () -> Unit,
)

/** [showTitle] once the board, which names the package, has scrolled away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PackageTopBar(
    facts: PackageFacts?,
    actions: PackageMenuActions,
    showTitle: Boolean,
    besideHome: Boolean,
    windowInsets: WindowInsets,
) {
    TopAppBar(
        windowInsets = windowInsets,
        title = {
            AnimatedVisibility(
                visible = showTitle && facts != null,
                enter = fadeIn(PracelyMotion.effects()),
                exit = fadeOut(PracelyMotion.effects()),
            ) {
                Text(
                    facts?.let { packageDisplayTitle(it.shipment, it.courierName) }.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = actions.onBack) {
                if (besideHome) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close package")
                } else {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            if (facts != null) {
                ShareMenu(facts)
                FavoriteButton(facts.shipment.isFavorite, actions.onToggleFavorite)
                MoreMenu(isArchived = facts.shipment.archivedAtEpochMillis != null, actions)
            }
        },
    )
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShareMenu(facts: PackageFacts) {
    val context = LocalContext.current
    val number = facts.shipment.trackingNumber.value
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.Share, contentDescription = "Share")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val title = packageDisplayTitle(facts.shipment, facts.courierName)
            MenuItem("Tracking link") {
                open = false
                val link = facts.websiteUrl ?: "Tracking $number via ${facts.courierName}"
                shareText(context, "$title\n$link", "Share tracking link")
            }
            MenuItem(if (facts.eventsNewestFirst.isEmpty()) "Status" else "Status and journey") {
                open = false
                shareText(
                    context,
                    packageTimelineText(facts.shipment, facts.courierName, facts.eventsNewestFirst),
                    "Share status",
                )
            }
            MenuItem("Tracking number only") {
                open = false
                shareText(context, number, "Share tracking number")
            }
        }
    }
}

@Composable
private fun MoreMenu(isArchived: Boolean, actions: PackageMenuActions) {
    var open by remember { mutableStateOf(false) }
    fun close(then: () -> Unit): () -> Unit = {
        open = false
        then()
    }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuItem("Rename", Icons.Outlined.Edit, onClick = close(actions.onRename))
            MenuItem("Change courier", Icons.Outlined.SwapHoriz, onClick = close(actions.onChangeCourier))
            if (isArchived) {
                MenuItem("Restore from archive", Icons.Outlined.Inventory2, onClick = close(actions.onRestore))
            } else {
                MenuItem("Archive", Icons.Outlined.Inventory2, onClick = close(actions.onArchive))
            }
            MenuItem("Report a problem", Icons.Outlined.Flag, onClick = close(actions.onReport))
            MenuItem("Delete", Icons.Outlined.Delete, isDestructive = true, onClick = close(actions.onDelete))
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    DropdownMenuItem(
        text = { Text(text, color = color) },
        onClick = onClick,
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, tint = color) } },
    )
}
