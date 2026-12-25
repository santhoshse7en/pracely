package com.pracely.core.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val ICON_TO_TEXT = 1.25f

/** A label with a line icon beside it. The icon grows with the user's text size. */
@Composable
fun IconText(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    color: Color = LocalContentColor.current,
    iconTint: Color = color,
    iconAtEnd: Boolean = false,
) {
    val iconSize = with(LocalDensity.current) { (style.fontSize * ICON_TO_TEXT).toDp() }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (!iconAtEnd) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight,
            color = color,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (iconAtEnd) {
            Spacer(Modifier.width(4.dp))
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(iconSize))
        }
    }
}
