package com.pracely.android.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pracely.android.ui.clipboard.ClipboardSuggestion
import com.pracely.core.ui.component.CourierLogo
import com.pracely.core.ui.component.Dock
import com.pracely.core.ui.component.MainButton
import com.pracely.core.ui.theme.PracelyMotion
import com.pracely.core.ui.theme.PracelySpacing
import com.pracely.core.ui.theme.inPhoneFont

/**
 * Where every package starts, always under the thumb. After a tracking number is copied it
 * offers that package instead; dismissing the offer brings the plain button back.
 */
@Composable
fun TrackDock(
    offer: ClipboardSuggestion?,
    isTracking: Boolean,
    onTrackOffer: () -> Unit,
    onDismissOffer: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Dock(modifier) {
        AnimatedContent(
            targetState = offer,
            transitionSpec = {
                fadeIn(PracelyMotion.effects()) togetherWith fadeOut(PracelyMotion.effects()) using
                    SizeTransform(clip = false) { _, _ -> PracelyMotion.spatial() }
            },
            label = "dock",
        ) { copied ->
            if (copied == null) {
                MainButton("Track package", onAdd, Modifier.testTag("fab_track"), Icons.Outlined.Add)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(PracelySpacing.xs)) {
                    OfferLine(copied, onDismissOffer)
                    MainButton("Track it", onTrackOffer, enabled = !isTracking)
                }
            }
        }
    }
}

@Composable
private fun OfferLine(offer: ClipboardSuggestion, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PracelySpacing.sm),
    ) {
        val courier = offer.courierId
        if (courier != null) {
            CourierLogo(courierId = courier, size = 36.dp)
        } else {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, Modifier.size(24.dp))
        }
        Text(
            offer.label,
            style = MaterialTheme.typography.titleMedium.inPhoneFont(),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, contentDescription = "Dismiss")
        }
    }
}
