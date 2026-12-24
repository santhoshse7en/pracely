package com.pracely.core.ui.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.theme.PracelySpacing

/**
 * Material 3 card with Pracely styling — tonal surface, large corners, standard ripple.
 * Use for shipment rows, settings sections, and grouped content.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PracelyCard(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.extraLarge
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    val elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 1.dp,
        focusedElevation = 1.dp,
        hoveredElevation = 1.dp,
    )
    val padding = Modifier.padding(PracelySpacing.cardPadding)

    when {
        onClick != null && onLongClick != null -> {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    ),
                shape = shape,
                colors = colors,
                elevation = elevation,
            ) {
                Column(modifier = padding, content = content)
            }
        }
        onClick != null -> {
            Card(
                onClick = onClick,
                modifier = modifier.fillMaxWidth(),
                enabled = enabled,
                shape = shape,
                colors = colors,
                elevation = elevation,
            ) {
                Column(modifier = padding, content = content)
            }
        }
        else -> {
            Card(
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                colors = colors,
                elevation = elevation,
            ) {
                Column(modifier = padding, content = content)
            }
        }
    }
}
