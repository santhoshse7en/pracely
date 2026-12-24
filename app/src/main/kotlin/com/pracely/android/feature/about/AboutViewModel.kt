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

    /** Couriers that refresh in-app today (DIRECT). Website-only stay out of this count. */
    val inAppCourierCount: Int =
        courierRegistry.all().count { it.access == CourierAccess.DIRECT }

    val inAppCourierSummary: String =
        courierRegistry.all()
            .filter { it.access == CourierAccess.DIRECT }
            .joinToString(" • ") { it.displayName }

    val websiteCourierSummary: String =
        courierRegistry.all()
            .filter { it.access != CourierAccess.DIRECT }
            .joinToString(" • ") { it.displayName }
}
