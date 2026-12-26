package com.pracely.android.feature.about

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pracely.android.BuildConfig
import com.pracely.android.ui.brand.PracelyRouteArt
import com.pracely.android.ui.brand.PracelyTagline
import com.pracely.android.ui.brand.PracelyWordmark
import com.pracely.android.ui.share.SUPPORT_EMAIL
import com.pracely.android.ui.share.emailSupport
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.Rule
import com.pracely.core.ui.component.SectionHeading
import com.pracely.core.ui.theme.PracelySpacing

private const val EASTER_EGG_TAPS = 7
private const val WEBSITE_URL = "https://santhoshse7en.github.io/pracely-pages/"
private const val PRIVACY_URL = "https://santhoshse7en.github.io/pracely-pages/privacy/"
private const val LICENSES_URL = "https://santhoshse7en.github.io/pracely-pages/licenses/"
private const val GITHUB_URL = "https://github.com/santhoshse7en"
private const val PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=com.pracely.android"
private const val PLAY_STORE_MARKET = "market://details?id=com.pracely.android"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutRoute(
    onBack: () -> Unit,
    viewModel: AboutViewModel = hiltViewModel(),
) {
    var showLicenses by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + PracelySpacing.lg),
        ) {
            ReadableColumn {
                Column(Modifier.padding(horizontal = PracelySpacing.screen)) {
                    AboutHeader()
                    SectionHeading("Couriers")
                    CourierNames("Tracked in Pracely", viewModel.inAppCouriers)
                    CourierNames("Opens the courier's website", viewModel.websiteCouriers)
                    Rule(Modifier.padding(top = PracelySpacing.sm))
                    SectionHeading("Help and feedback")
                    HelpLinks()
                    Rule(Modifier.padding(top = PracelySpacing.sm))
                    SectionHeading("Legal")
                    LegalLinks(onLicenses = { showLicenses = true })
                    Text(
                        "Built in India by M Santhosh Kumar, independent Android developer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = PracelySpacing.lg),
                    )
                }
            }
        }
    }

    if (showLicenses) LicensesDialog(onDismiss = { showLicenses = false })
}

@Composable
private fun AboutHeader() {
    var logoTaps by remember { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = PracelySpacing.lg)
            .clickable(interactionSource = null, indication = null) { logoTaps++ },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PracelySpacing.md),
    ) {
        PracelyRouteArt(symbolSize = 96.dp)
        PracelyWordmark(height = 44.dp, contentDescription = "Pracely")
        PracelyTagline()
        Text(
            "Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (logoTaps >= EASTER_EGG_TAPS) {
        AlertDialog(
            onDismissRequest = { logoTaps = 0 },
            title = { Text("Achievement unlocked") },
            text = { Text("Parcel Detective. Thanks for exploring Pracely.") },
            confirmButton = { TextButton(onClick = { logoTaps = 0 }) { Text("Nice") } },
        )
    }
}

@Composable
private fun CourierNames(title: String, names: List<String>) {
    if (names.isEmpty()) return
    Column(Modifier.padding(vertical = PracelySpacing.xs)) {
        Text(
            "$title (${names.size})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(names.joinToString(", "), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun HelpLinks() {
    val context = LocalContext.current
    ActionRow(
        title = "Contact support",
        icon = Icons.Outlined.Email,
        onClick = {
            if (!emailSupport(context, subject = "Pracely feedback")) {
                Toast.makeText(context, "No email app found. Write to $SUPPORT_EMAIL", Toast.LENGTH_LONG).show()
            }
        },
    )
    ActionRow(
        title = "Rate Pracely",
        icon = Icons.Outlined.StarRate,
        onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_MARKET))) }
                .onFailure { PracelyBrowser.openUrl(context, PLAY_STORE_URL) }
        },
    )
    ActionRow("Website", { PracelyBrowser.openUrl(context, WEBSITE_URL) }, icon = Icons.Outlined.Language)
    ActionRow("GitHub", { PracelyBrowser.openUrl(context, GITHUB_URL) }, icon = Icons.Outlined.Code)
}

@Composable
private fun LegalLinks(onLicenses: () -> Unit) {
    val context = LocalContext.current
    ActionRow("Privacy policy", { PracelyBrowser.openUrl(context, PRIVACY_URL) }, icon = Icons.Outlined.Policy)
    ActionRow("Open-source licenses", onLicenses, icon = Icons.Outlined.Description, opensMore = true)
}

@Composable
private fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open-source licenses") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Apache License 2.0: AndroidX (including Room, WorkManager, DataStore and Compose), " +
                        "Material 3, Hilt, Kotlin with Coroutines and Serialization, OkHttp and Timber.\n\n" +
                        "BSD 2-Clause License: MapLibre Native.\n\n" +
                        "SIL Open Font License 1.1: Quicksand, © 2011 The Quicksand Project Authors.\n\n" +
                        "Google's Play In-App Review library is not open source. It comes under the " +
                        "Play Core Software Development Kit Terms of Service.\n\n" +
                        "Maps: OpenFreeMap tiles, © OpenMapTiles, data from OpenStreetMap contributors.\n\n" +
                        "Full third-party notices are also published at " +
                        "santhoshse7en.github.io/pracely-pages/licenses/.",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    PracelyBrowser.openUrl(context, LICENSES_URL)
                },
            ) { Text("View online") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
