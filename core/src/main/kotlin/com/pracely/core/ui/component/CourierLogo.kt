// Filename hosts brand data + logo composables together.
@file:Suppress("MatchingDeclarationName")

package com.pracely.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pracely.core.R
import com.pracely.domain.model.CourierId

/**
 * On-device courier brand mark — bundled colors/glyphs, never fetched from the network.
 */
data class CourierBrand(
    val displayName: String,
    val monogram: String,
    val background: Color,
    val foreground: Color,
)

@Suppress("LongMethod", "CyclomaticComplexMethod") // Brand table — one entry per courier.
fun courierBrand(courierId: CourierId): CourierBrand = when (courierId.value) {
    CourierId.Delhivery.value -> brand("Delhivery", "De", 0xFF1A1A1A, Color.White)
    CourierId.Ekart.value -> brand("Ekart", "Ek", 0xFF2874F0, Color.White)
    CourierId.BlueDart.value -> brand("Blue Dart", "BD", 0xFF0033A0, Color.White)
    CourierId.Dtdc.value -> brand("DTDC", "DT", 0xFF142C5F, Color.White)
    CourierId.Xpressbees.value -> brand("Xpressbees", "Xb", 0xFFFF6A00, Color.White)
    CourierId.EcomExpress.value -> brand("Ecom Express", "Ee", 0xFF00A651, Color.White)
    CourierId.IndiaPost.value -> brand("India Post", "IP", 0xFFC8102E, Color.White)
    CourierId.AmazonLogistics.value -> brand("Amazon", "Am", 0xFF232F3E, Color(0xFFFF9900))
    CourierId.Shadowfax.value -> brand("Shadowfax", "Sf", 0xFF007868, Color.White)
    CourierId.Valmo.value -> brand("Valmo", "Vl", 0xFF0A1A2F, Color.White)
    CourierId.Trackon.value -> brand("Trackon", "Tr", 0xFFB71C1C, Color.White)
    CourierId.Gati.value -> brand("Gati", "Ga", 0xFF00628B, Color.White)
    CourierId.Allcargo.value -> brand("Allcargo", "Ac", 0xFFE31C23, Color.White)
    CourierId.ShreeMaruti.value -> brand("Shree Maruti", "SM", 0xFF003366, Color.White)
    CourierId.StCourier.value -> brand("ST Courier", "ST", 0xFF1B7A3A, Color.White)
    CourierId.Zopoxo.value -> brand("Zopoxo", "Zo", 0xFF0A0F3C, Color.White)
    else -> CourierBrand(
        displayName = courierId.value.replaceFirstChar { it.uppercase() },
        monogram = courierId.value.take(2).replaceFirstChar { it.uppercase() },
        background = Color(0xFF5B6472),
        foreground = Color.White,
    )
}

private fun brand(name: String, monogram: String, bg: Long, fg: Color) =
    CourierBrand(name, monogram, Color(bg), fg)

@Suppress("CyclomaticComplexMethod") // Brand table — one entry per courier.
private fun courierLogoDrawable(courierId: CourierId): Int? = when (courierId.value) {
    CourierId.BlueDart.value -> R.drawable.courier_bluedart
    CourierId.Delhivery.value -> R.drawable.courier_delhivery
    CourierId.Ekart.value -> R.drawable.courier_ekart
    CourierId.Dtdc.value -> R.drawable.courier_dtdc
    CourierId.Xpressbees.value -> R.drawable.courier_xpressbees
    CourierId.Shadowfax.value -> R.drawable.courier_shadowfax
    CourierId.Valmo.value -> R.drawable.courier_valmo
    CourierId.Trackon.value -> R.drawable.courier_trackon
    CourierId.Gati.value -> R.drawable.courier_gati
    CourierId.Allcargo.value -> R.drawable.courier_allcargo
    CourierId.ShreeMaruti.value -> R.drawable.courier_shreemaruti
    CourierId.StCourier.value -> R.drawable.courier_stcourier
    CourierId.IndiaPost.value -> R.drawable.courier_indiapost
    CourierId.Zopoxo.value -> R.drawable.courier_zopoxo
    else -> null
}

/** Decorative: every place that shows the mark also writes the courier name, so TalkBack skips it. */
@Composable
fun CourierLogo(
    courierId: CourierId,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    showMark: Boolean = true,
) {
    val brand = remember(courierId) { courierBrand(courierId) }
    val drawableId = remember(courierId) { courierLogoDrawable(courierId) }
    val shape = RoundedCornerShape(size * 0.28f)
    // Theme chip — adapts to light / dark / dynamic; avoids white holes on dark surfaces.
    val chipBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val chipBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    if (drawableId != null && showMark) {
        Box(
            modifier = modifier
                .clearAndSetSemantics { }
                .size(size)
                .clip(shape)
                .background(chipBackground)
                .border(width = 1.dp, color = chipBorder, shape = shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(drawableId),
                contentDescription = null,
                // Edge-to-edge inside the chip — assets are already square 128×128.
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        return
    }

    Box(
        modifier = modifier
            .clearAndSetSemantics { }
            .size(size)
            .clip(shape)
            .background(brand.background)
            .border(width = 1.dp, color = chipBorder, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        if (showMark) {
            Text(
                text = brand.monogram,
                color = brand.foreground,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
