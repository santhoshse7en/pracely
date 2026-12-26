package com.pracely.android.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont
import com.pracely.domain.model.CourierId

/** Bottom sheet to pick a courier; [likely] matches for the number come first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourierPickerSheet(
    couriers: List<CourierOption>,
    selectedId: CourierId?,
    onSelect: (CourierId) -> Unit,
    onDismiss: () -> Unit,
    likely: List<CourierOption> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val remaining = remember(couriers, likely) { couriers - likely.toSet() }
    val popular = remember(remaining) {
        POPULAR_COURIER_IDS.mapNotNull { id -> remaining.firstOrNull { it.id == id } }
    }
    val others = remember(remaining) {
        remaining.filterNot { it.id in POPULAR_COURIER_IDS }
            .sortedBy { it.name.lowercase() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        ReadableColumn {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .selectableGroup()
                    .padding(bottom = PracelySpacing.lg),
            ) {
                Text(
                    text = "Choose courier",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(horizontal = PracelySpacing.screen)
                        .semantics { heading() },
                )
                CourierGroup("Fits this number", likely, selectedId, onSelect)
                CourierGroup("Popular", popular, selectedId, onSelect)
                CourierGroup("Others", others, selectedId, onSelect)
            }
        }
    }
}

@Composable
private fun CourierGroup(
    title: String,
    couriers: List<CourierOption>,
    selectedId: CourierId?,
    onSelect: (CourierId) -> Unit,
) {
    if (couriers.isEmpty()) return
    SectionHeading(
        title,
        Modifier.padding(horizontal = PracelySpacing.screen),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    couriers.forEach { CourierRow(it, selected = it.id == selectedId, onSelect = onSelect) }
}

@Composable
private fun CourierRow(option: CourierOption, selected: Boolean, onSelect: (CourierId) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(option.id) })
            .heightIn(min = 56.dp)
            .padding(horizontal = PracelySpacing.screen, vertical = PracelySpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.md),
    ) {
        CourierLogo(courierId = option.id, size = 36.dp)
        Text(
            text = option.name,
            style = MaterialTheme.typography.titleMedium.inPhoneFont(),
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Popular India couriers first — ranked by 2026 consumer use-case strength. */
private val POPULAR_COURIER_IDS = listOf(
    CourierId.Delhivery, // eCommerce & D2C
    CourierId.Xpressbees, // eCommerce runner-up
    CourierId.BlueDart, // Premium / fastest intercity
    CourierId.Dtdc, // Premium runner-up
    CourierId.Shadowfax, // Same-day / hyperlocal
    CourierId.Ekart, // Same-day runner-up
    CourierId.IndiaPost, // Cheapest + rural
    CourierId.Professional, // Cheapest runner-up
    CourierId.Gati, // B2B & heavy cargo
)
