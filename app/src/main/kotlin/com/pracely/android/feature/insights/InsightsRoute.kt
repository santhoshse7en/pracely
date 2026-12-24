package com.pracely.android.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsRoute(
    onBack: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val insights by viewModel.insights.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Insights") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        val data = insights
        when {
            data == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            data.totalShipments == 0 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                InsightsEmptyState()
            }
            else -> {
                val showUnlockBanner = rememberEstimatesUnlockPulse(
                    deliveredCount = data.deliveredCount,
                    medianHours = data.medianDeliveryHours,
                )
                val favoriteInsight = remember(data.favoriteCourierId, data.courierStats) {
                    data.favoriteCourierId?.let { id ->
                        data.courierStats.firstOrNull { it.courierId == id }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(all = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { InsightsHeader() }
                    item { EstimatesUnlockedBanner(visible = showUnlockBanner) }
                    item { InsightsStatRow(data = data) }
                    if (!data.hasRichInsights && data.deliveredCount > 0) {
                        item { InsightsUnlockHint(data.deliveredCount) }
                    }
                    item {
                        TypicalDeliveryCard(
                            deliveredCount = data.deliveredCount,
                            medianHours = data.medianDeliveryHours,
                            averageHours = data.averageDeliveryHours,
                        )
                    }
                    if (favoriteInsight != null && data.favoriteCourierName != null) {
                        item {
                            FavoriteCourierCard(
                                name = data.favoriteCourierName!!,
                                shipmentCount = favoriteInsight.shipmentCount,
                                averageHours = favoriteInsight.averageDeliveryHours,
                            )
                        }
                    }
                    if (data.hasRichInsights) {
                        item { RichInsightsGrid(data) }
                        item {
                            DeliverySpeedRow(
                                fastestHours = data.fastestDeliveryHours,
                                slowestHours = data.slowestDeliveryHours,
                            )
                        }
                        if (data.recentJourneyLabels.size >= 2) {
                            item { DeliveryRouteCard(labels = data.recentJourneyLabels) }
                        }
                    }
                    item {
                        YourCouriersSection(
                            couriers = data.courierStats,
                            favoriteCourierId = data.favoriteCourierId,
                        )
                    }
                    item { InsightsPrivacyFooter() }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}
