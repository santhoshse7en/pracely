package com.pracely.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.withEvenFigures

/** One of a few choices. The chosen one is solid ink, so it reads without relying on color. */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        label = {
            Text(
                if (count == null) label else "$label $count",
                style = MaterialTheme.typography.labelLarge.withEvenFigures(),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.onSurface,
            selectedLabelColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

/** Chips that scroll sideways to the edge of the screen. */
@Composable
fun ChipRow(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = PracelySpacing.screen),
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
        content = content,
    )
}

/** One answer from a few, all visible. Chips wrap when large text needs the room. */
@Composable
fun <T> ChoiceGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = PracelySpacing.sm)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (supporting != null) {
            Text(
                supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier
                .padding(top = PracelySpacing.xxs)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
        ) {
            options.forEach { option ->
                ChoiceChip(
                    label = label(option),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                )
            }
        }
    }
}
