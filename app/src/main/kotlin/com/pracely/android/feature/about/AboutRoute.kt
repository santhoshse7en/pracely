package com.pracely.android.feature.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pracely.android.BuildConfig
import com.pracely.android.ui.brand.PracelyBrandPillars
import com.pracely.android.ui.brand.PracelyBrandSymbol
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.icon.PracelyIcons

private const val EASTER_EGG_TAPS = 7
private const val CONTACT_EMAIL = "santhoshse7en@gmail.com"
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
    val context = LocalContext.current
    var logoTaps by remember { mutableIntStateOf(0) }
    var showEasterEgg by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    val version = remember { formatVersion(BuildConfig.VERSION_NAME) }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Open-source licenses") },
            text = {
                Text(
                    "Pracely includes AndroidX / Jetpack, Material 3, Hilt, OkHttp, " +
                        "Kotlin Serialization, Coil, and Timber — primarily under the Apache License 2.0.\n\n" +
                        "Full third-party notices are also published at " +
                        "santhoshse7en.github.io/pracely-pages/licenses/.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLicenses = false
                        PracelyBrowser.openUrl(context, LICENSES_URL)
                    },
                ) { Text("View online") }
            },
            dismissButton = {
                TextButton(onClick = { showLicenses = false }) { Text("Close") }
            },
        )
    }

    if (showEasterEgg) {
        AlertDialog(
            onDismissRequest = { showEasterEgg = false },
            title = { Text("Achievement unlocked") },
            text = {
                Text(
                    "Parcel Detective — thanks for exploring Pracely.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showEasterEgg = false }) { Text("Nice") }
            },
        )
    }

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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1 — Hero (cardless — transparent symbol floats on the page)
            AboutFadeSection(index = 0) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                logoTaps++
                                if (logoTaps >= EASTER_EGG_TAPS) {
                                    showEasterEgg = true
                                    logoTaps = 0
                                }
                            },
                        ),
                ) {
                    PracelyBrandSymbol(
                        size = 128.dp,
                        modifier = Modifier.shadow(
                            elevation = 3.dp,
                            shape = RoundedCornerShape(28.dp),
                            clip = false,
                            ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        ),
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "Pracely",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "A local-first delivery tracker\nfor India",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // 2 — What Pracely stands for
            AboutFadeSection(index = 1) {
                AboutCard(tone = AboutCardTone.Standard) {
                    SectionTitle("What Pracely stands for")
                    Spacer(Modifier.height(12.dp))
                    PracelyBrandPillars()
                }
            }

            // 3 — Privacy
            AboutFadeSection(index = 2) {
                AboutCard(tone = AboutCardTone.Standard) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = PracelyIcons.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        SectionTitle("Privacy")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your delivery history stays on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrivacyOnDeviceDemo()
                }
            }

            // 4 — Product stats
            AboutFadeSection(index = 3) {
                AboutCard(tone = AboutCardTone.Feature) {
                    SectionTitle("Built in India")
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        MetricCell(
                            value = "${viewModel.inAppCourierCount}",
                            label = "Supported couriers",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            value = "100%",
                            label = "Local-first",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (viewModel.inAppCourierSummary.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = viewModel.inAppCourierSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (viewModel.websiteCourierSummary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Website open: ${viewModel.websiteCourierSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        MetricCell("0", "Accounts", Modifier.weight(1f))
                        MetricCell("0", "Ads", Modifier.weight(1f))
                        MetricCell("0", "Analytics", Modifier.weight(1f))
                    }
                }
            }

            // 5 — Philosophy
            AboutFadeSection(index = 4) {
                AboutCard(tone = AboutCardTone.Standard) {
                    SectionTitle("Philosophy")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Package tracking should respect your privacy.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(10.dp))
                    PhilosophyLine("No accounts")
                    PhilosophyLine("No subscriptions")
                    PhilosophyLine("No ads")
                    PhilosophyLine("No cloud history")
                    PhilosophyLine("Built for Android")
                }
            }

            // 6 — Carriers (shipped product story — no engineering roadmap)
            AboutFadeSection(index = 5) {
                AboutCard(tone = AboutCardTone.Standard) {
                    SectionTitle("Carriers")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Tracked directly in Pracely",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    RoadmapItem("Delhivery", done = true)
                    RoadmapItem("Ekart", done = true)
                    RoadmapItem("Blue Dart", done = true)
                    RoadmapItem("Xpressbees", done = true)
                    RoadmapItem("Shadowfax", done = true)
                    RoadmapItem("Valmo", done = true)
                    RoadmapItem("Gati", done = true)
                    RoadmapItem("Allcargo", done = true)
                    RoadmapItem("Shree Maruti", done = true)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Opens official courier website",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    RoadmapItem("DTDC", done = true)
                    RoadmapItem("India Post", done = true)
                    RoadmapItem("Trackon", done = true)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "More carriers are on the way.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 7 — Independent developer
            AboutFadeSection(index = 6) {
                AboutCard(tone = AboutCardTone.Standard) {
                    Text(
                        text = "BUILT BY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "M Santhosh Kumar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Independent Android developer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Email,
                        title = "Contact",
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$CONTACT_EMAIL")
                                    putExtra(Intent.EXTRA_SUBJECT, "Pracely feedback")
                                },
                            )
                        },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Language,
                        title = "Website",
                        onClick = { PracelyBrowser.openUrl(context, WEBSITE_URL) },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Code,
                        title = "GitHub",
                        onClick = { PracelyBrowser.openUrl(context, GITHUB_URL) },
                    )
                }
            }

            // 8 — Support & links
            AboutFadeSection(index = 7) {
                AboutCard(tone = AboutCardTone.Standard) {
                    SectionTitle("Support & legal")
                    Spacer(Modifier.height(4.dp))
                    AboutLinkRow(
                        icon = null,
                        title = "Version",
                        trailing = version,
                        onClick = null,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Policy,
                        title = "Privacy Policy",
                        onClick = { PracelyBrowser.openUrl(context, PRIVACY_URL) },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Code,
                        title = "Open-source licenses",
                        onClick = { showLicenses = true },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.Email,
                        title = "Contact support",
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$CONTACT_EMAIL")
                                    putExtra(Intent.EXTRA_SUBJECT, "Pracely feedback")
                                },
                            )
                        },
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    AboutLinkRow(
                        icon = Icons.Outlined.StarRate,
                        title = "Rate Pracely",
                        onClick = {
                            val market = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_MARKET))
                            runCatching { context.startActivity(market) }
                                .onFailure {
                                    PracelyBrowser.openUrl(context, PLAY_STORE_URL)
                                }
                        },
                    )
                }
            }

            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .size(24.dp),
            )
            Text(
                text = "Thank you for using Pracely.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Built with care in India.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun MetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(vertical = 4.dp, horizontal = 2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PhilosophyLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "·",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(16.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun RoadmapItem(label: String, done: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = if (done) "Done" else "Planned",
            tint = if (done) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector?,
    title: String,
    trailing: String? = null,
    onClick: (() -> Unit)?,
) {
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    }
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatVersion(raw: String): String = raw.ifBlank { "1.0.0" }
