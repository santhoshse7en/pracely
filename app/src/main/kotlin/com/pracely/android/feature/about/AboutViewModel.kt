package com.pracely.android.feature.about

import androidx.lifecycle.ViewModel
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.model.CourierAccess
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AboutViewModel @Inject constructor(
    courierRegistry: CourierRegistry,
) : ViewModel() {

    /** Couriers that refresh in-app today (DIRECT). */
    val inAppCouriers: List<String> =
        courierRegistry.all().filter { it.access == CourierAccess.DIRECT }.map { it.displayName }

    /** Couriers that only show tracking on their own website. */
    val websiteCouriers: List<String> =
        courierRegistry.all().filter { it.access != CourierAccess.DIRECT }.map { it.displayName }
}
