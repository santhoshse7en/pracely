package com.pracely.android.feature.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val AboutCardShape = RoundedCornerShape(30.dp)

enum class AboutCardTone { Standard, Feature }

@Composable
fun AboutFadeSection(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 55).toLong())
        visible = true
    }
    val lift by animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "lift",
    )
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.graphicsLayer {
            scaleX = lift
            scaleY = lift
        },
        enter = fadeIn(tween(480)) + scaleIn(initialScale = 0.94f) +
            slideInVertically(tween(480, easing = FastOutSlowInEasing)) { it / 6 },
    ) {
        content()
    }
}

@Composable
fun AboutCard(
    modifier: Modifier = Modifier,
    tone: AboutCardTone = AboutCardTone.Standard,
    content: @Composable () -> Unit,
) {
    val shape = AboutCardShape
    val container = when (tone) {
        AboutCardTone.Standard -> MaterialTheme.colorScheme.surfaceContainerHigh
        AboutCardTone.Feature -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = container,
        tonalElevation = if (tone == AboutCardTone.Feature) 2.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(
                when (tone) {
                    AboutCardTone.Feature -> 22.dp
                    AboutCardTone.Standard -> 20.dp
                },
            ),
        ) {
            content()
        }
    }
}

@Composable
fun AboutCheckLine(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 3.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Phone-only privacy — everything stays on device. */
@Composable
fun PrivacyOnDeviceDemo(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .padding(vertical = 20.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.PhoneAndroid,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your phone",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier.height(14.dp))
        AboutCheckLine("Packages")
        AboutCheckLine("History")
        AboutCheckLine("Timelines")
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Couriers only get the tracking number.",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = accent,
        )
    }
}
