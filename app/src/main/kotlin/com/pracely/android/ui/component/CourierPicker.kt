package com.pracely.android.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.component.CourierLogo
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Choose courier",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            if (likely.isNotEmpty()) {
                CourierSheetLabel("Likely matches")
                CourierSheetRows(likely, selectedId, onSelect)
                CourierSheetDivider()
            }
            CourierSheetRows(popular, selectedId, onSelect)
            if (others.isNotEmpty()) {
                CourierSheetDivider()
                CourierSheetLabel("Others")
                CourierSheetRows(others, selectedId, onSelect)
            }
        }
    }
}

@Composable
private fun CourierSheetLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun CourierSheetDivider() {
    Spacer(Modifier.height(8.dp))
    HorizontalDivider()
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun CourierSheetRows(
    options: List<CourierOption>,
    selectedId: CourierId?,
    onSelect: (CourierId) -> Unit,
) {
    options.forEach { option ->
        CourierSheetRow(
            option = option,
            selected = option.id == selectedId,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun CourierSheetRow(
    option: CourierOption,
    selected: Boolean,
    onSelect: (CourierId) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = { onSelect(option.id) },
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CourierLogo(courierId = option.id, size = 36.dp)
        Spacer(Modifier.size(12.dp))
        Text(
            text = option.name,
            style = MaterialTheme.typography.titleMedium.inPhoneFont(),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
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
