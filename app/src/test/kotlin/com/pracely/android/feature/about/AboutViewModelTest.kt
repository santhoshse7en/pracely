package com.pracely.android.feature.about

import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class AboutViewModelTest {

    @Test
    fun couriersComeFromTheRegistry() {
        val vm = AboutViewModel(DefaultCourierRegistry(listOf(DelhiveryCourierProvider())))
        assertEquals(listOf("Delhivery"), vm.inAppCouriers)
        assertEquals(emptyList<String>(), vm.websiteCouriers)
    }
}
