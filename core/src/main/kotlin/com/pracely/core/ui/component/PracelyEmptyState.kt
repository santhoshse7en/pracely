package com.pracely.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.pracely.core.ui.theme.PracelySpacing

/**
 * Shared empty / error surface. Feature screens compose this — no business logic.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracelyEmptyState(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    emoji: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PracelySpacing.lg, vertical = PracelySpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (emoji != null) {
            Text(text = emoji, style = MaterialTheme.typography.displayMedium)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            val label = actionLabel
            val action = onAction
            Surface(
                onClick = action,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = PracelySpacing.sm)
                    .sizeIn(minHeight = PracelySpacing.touchTarget),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(
                        horizontal = PracelySpacing.lg,
                        vertical = PracelySpacing.sm,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
