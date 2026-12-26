@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.packages

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.pracely.android.ui.component.RenamePackageDialog
import com.pracely.android.ui.format.packageDisplayTitle
import com.pracely.android.ui.share.packageStatusText
import com.pracely.android.ui.share.shareText
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest

/** Which row is swiped open, and which package has its menu or rename dialog open. */
@Stable
class PackageListState(
    val courierName: (CourierId) -> String,
    val isWebsiteOnly: (CourierId) -> Boolean,
    val perform: (suspend PackageActions.() -> Unit) -> Unit,
) {
    var openRow by mutableStateOf<ShipmentId?>(null)
    var menuFor by mutableStateOf<Shipment?>(null)
    var renaming by mutableStateOf<Shipment?>(null)

    fun nameOf(shipment: Shipment): String = packageDisplayTitle(shipment, courierName(shipment.courierId))

    fun share(context: Context, shipment: Shipment) =
        shareText(context, packageStatusText(shipment, courierName(shipment.courierId)), "Share package")
}

/**
 * Makes anything showing a package behave the same: swipe for the quick actions, hold for all
 * of them, and the same list in a screen reader's actions menu.
 */
@Composable
fun SwipeablePackage(
    shipment: Shipment,
    state: PackageListState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    content: @Composable (modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val leading = leadingActions(shipment, state, onShare = { state.share(context, shipment) })
    val archive = archiveAction(shipment, state)
    val delete = SwipeAction(
        icon = Icons.Outlined.Delete,
        label = "Delete",
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        onClick = { state.perform { delete(shipment) } },
    )
    SwipeActionsRow(
        leadingActions = leading,
        trailingMain = archive,
        trailingMore = delete,
        closeSignal = state.openRow != null && state.openRow != shipment.id,
        onOpened = { state.openRow = shipment.id },
        modifier = modifier.clip(shape),
    ) { isOpen, close ->
        Box(Modifier.background(MaterialTheme.colorScheme.surface)) {
            content(
                Modifier.swipeActionsForScreenReader(leading + archive + delete),
                { if (isOpen) close() else onOpen() },
                { state.menuFor = shipment },
            )
        }
    }
}

@Composable
private fun leadingActions(
    shipment: Shipment,
    state: PackageListState,
    onShare: () -> Unit,
): List<SwipeAction> {
    val neutral = MaterialTheme.colorScheme.surfaceContainerHighest
    val onNeutral = MaterialTheme.colorScheme.onSurface
    val canMarkDelivered = !shipment.status.isTerminal && !shipment.manualDelivered &&
        shipment.archivedAtEpochMillis == null
    return listOfNotNull(
        SwipeAction(
            icon = Icons.Outlined.Check,
            label = "Delivered",
            spokenLabel = "Mark delivered",
            containerColor = PracelyThemeTokens.status.delivered,
            contentColor = MaterialTheme.colorScheme.surface,
            onClick = { state.perform { markDelivered(shipment) } },
        ).takeIf { canMarkDelivered },
        SwipeAction(
            icon = if (shipment.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
            label = if (shipment.isFavorite) "Remove" else "Favorite",
            spokenLabel = if (shipment.isFavorite) "Remove from favorites" else "Add to favorites",
            containerColor = neutral,
            contentColor = onNeutral,
            onClick = { state.perform { toggleFavorite(shipment) } },
        ),
        SwipeAction(
            icon = Icons.Outlined.Share,
            label = "Share",
            containerColor = neutral,
            contentColor = onNeutral,
            onClick = onShare,
        ),
    )
}

@Composable
private fun archiveAction(shipment: Shipment, state: PackageListState): SwipeAction {
    val archived = shipment.archivedAtEpochMillis != null
    return SwipeAction(
        icon = if (archived) Icons.Outlined.Unarchive else Icons.Outlined.Inventory2,
        label = if (archived) "Restore" else "Archive",
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        onClick = { state.perform { toggleArchived(shipment) } },
    )
}

/** The hold menu, the rename dialog and Undo. One per screen that lists packages. */
@Composable
fun PackageListOverlays(
    state: PackageListState,
    undoOffers: SharedFlow<PackageUndo>,
    snackbar: SnackbarHostState,
) {
    LaunchedEffect(state, undoOffers) {
        undoOffers.collectLatest { change ->
            val done = when (change) {
                is PackageUndo.Deleted -> "deleted"
                is PackageUndo.MarkedDelivered -> "marked delivered"
                is PackageUndo.Archived -> "archived"
            }
            val result = snackbar.showSnackbar(
                message = "${state.nameOf(change.shipment)} $done",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) state.perform { undo(change) }
        }
    }
    state.menuFor?.let { PackageMenuSheet(it, state) }
    state.renaming?.let { shipment ->
        RenamePackageDialog(
            currentTitle = shipment.title.orEmpty(),
            onDismiss = { state.renaming = null },
            onConfirm = { title ->
                state.perform { rename(shipment, title) }
                state.renaming = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackageMenuSheet(shipment: Shipment, state: PackageListState) {
    val context = LocalContext.current
    val close = { state.menuFor = null }
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PracelySpacing.lg)
                .navigationBarsPadding(),
        ) {
            Text(
                state.nameOf(shipment),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(bottom = PracelySpacing.xs)
                    .semantics { heading() },
            )
            ActionRow("Rename", icon = Icons.Outlined.DriveFileRenameOutline, onClick = {
                close()
                state.renaming = shipment
            })
            val share = { state.share(context, shipment) }
            val actions = leadingActions(shipment, state, share) + archiveAction(shipment, state)
            actions.forEach { action ->
                ActionRow(action.spokenLabel, icon = action.icon, onClick = {
                    close()
                    action.onClick()
                })
            }
            ActionRow(
                "Delete",
                icon = Icons.Outlined.Delete,
                tint = MaterialTheme.colorScheme.error,
                onClick = {
                    close()
                    state.perform { delete(shipment) }
                },
            )
        }
    }
}

@Composable
fun rememberPackageListState(
    courierName: (CourierId) -> String,
    isWebsiteOnly: (CourierId) -> Boolean,
    perform: (suspend PackageActions.() -> Unit) -> Unit,
): PackageListState = remember { PackageListState(courierName, isWebsiteOnly, perform) }
