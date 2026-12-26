package com.pracely.android.feature.insights

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.core.ui.component.PracelyEmptyState
import com.pracely.core.ui.component.SlowLoading

/** "Delivery times": how long packages take to reach you, and which courier is quickest. */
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
                title = { Text("Delivery times") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize()) {
            val data = insights
            when {
                data == null -> SlowLoading()
                data.deliveredCount == 0 -> PracelyEmptyState(
                    title = "No deliveries to time yet",
                    message = "Once packages arrive, this shows how long each courier takes to reach you.",
                )
                else -> DeliveryTimes(data, bottom = padding.calculateBottomPadding())
            }
        }
    }
}
