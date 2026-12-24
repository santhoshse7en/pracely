package com.pracely.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pracely.core.ui.icon.PracelyIcons
import com.pracely.domain.intelligence.PackageKind

/** Circular avatar for what the package *is* (shoes / laptop / shopping…). */
@Composable
fun PackageKindAvatar(
    kind: PackageKind,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    background: Color = tint.copy(alpha = 0.14f),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = packageKindIcon(kind),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

@Suppress("CyclomaticComplexMethod") // Exhaustive enum → icon table; complexity is nominal.
fun packageKindIcon(kind: PackageKind): ImageVector = when (kind) {
    PackageKind.SHOES -> PracelyIcons.Shoe
    PackageKind.LAPTOP -> PracelyIcons.Laptop
    PackageKind.PHONE, PackageKind.AMAZON_ORDER -> PracelyIcons.Phone
    PackageKind.CREDIT_CARD -> PracelyIcons.CreditCard
    PackageKind.GOVERNMENT_DOCUMENT -> PracelyIcons.IdCard
    PackageKind.APPLE_DELIVERY -> PracelyIcons.Phone
    PackageKind.SHOPPING -> Icons.Outlined.ShoppingBag
    PackageKind.ELECTRONICS -> Icons.Outlined.Devices
    PackageKind.BEAUTY -> Icons.Outlined.Spa
    PackageKind.FASHION -> Icons.Outlined.Checkroom
    PackageKind.BOOKS -> Icons.AutoMirrored.Outlined.MenuBook
    PackageKind.FOOD -> Icons.Outlined.Restaurant
    PackageKind.PHARMACY -> Icons.Outlined.LocalPharmacy
    PackageKind.GENERIC -> PracelyIcons.Package
}
