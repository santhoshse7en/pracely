package com.pracely.android.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pracely.domain.insights.DeliveryInsights
import com.pracely.domain.repository.ShipmentReadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class InsightsViewModel @Inject constructor(
    readRepository: ShipmentReadRepository,
) : ViewModel() {
    val insights: StateFlow<DeliveryInsights?> = readRepository.observeDeliveryInsights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
