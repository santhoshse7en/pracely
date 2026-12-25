package com.pracely.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationAccessTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val access = NotificationAccess(context)

    @Test
    fun everythingAllowed() {
        assertEquals(SystemNotifications.ALLOWED, access.current())
    }

    @Test
    fun appSwitchedOffInAndroid_isBlocked() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertEquals(SystemNotifications.BLOCKED, access.current())
    }

    @Test
    fun oneChannelSwitchedOff_isPartlyBlocked() {
        channel(NotificationDispatcherImpl.CHANNEL_DELIVERY, NotificationManager.IMPORTANCE_NONE)
        channel(NotificationDispatcherImpl.CHANNEL_EXCEPTIONS, NotificationManager.IMPORTANCE_HIGH)
        assertEquals(SystemNotifications.PARTLY_BLOCKED, access.current())
    }

    @Test
    fun bothChannelsSwitchedOff_isBlocked() {
        channel(NotificationDispatcherImpl.CHANNEL_DELIVERY, NotificationManager.IMPORTANCE_NONE)
        channel(NotificationDispatcherImpl.CHANNEL_EXCEPTIONS, NotificationManager.IMPORTANCE_NONE)
        assertEquals(SystemNotifications.BLOCKED, access.current())
    }

    private fun channel(id: String, importance: Int) =
        manager.createNotificationChannel(NotificationChannel(id, id, importance))
}
