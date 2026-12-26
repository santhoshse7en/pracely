package com.pracely.core.notification

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.UserPreferences
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LockScreenNotificationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun hidden_onAPhoneThatShowsEverything_staysOffTheLockScreen() = runTest {
        phoneShowsPrivateNotifications(true)
        assertThat(post(LockScreenNotificationMode.REDACT).visibility)
            .isEqualTo(Notification.VISIBILITY_SECRET)
    }

    @Test
    fun hidden_whenThePhoneDoesNotSay_staysOffTheLockScreen() = runTest {
        assertThat(post(LockScreenNotificationMode.REDACT).visibility)
            .isEqualTo(Notification.VISIBILITY_SECRET)
    }

    @Test
    fun hidden_onAPhoneThatHidesDetails_showsPackageUpdate() = runTest {
        phoneShowsPrivateNotifications(false)
        val posted = post(LockScreenNotificationMode.REDACT)
        assertThat(posted.visibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
        assertThat(posted.publicVersion.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Package update")
    }

    @Test
    fun shown_isPublic() = runTest {
        phoneShowsPrivateNotifications(true)
        assertThat(post(LockScreenNotificationMode.SHOW_DETAILS).visibility)
            .isEqualTo(Notification.VISIBILITY_PUBLIC)
    }

    private fun phoneShowsPrivateNotifications(shows: Boolean) {
        Settings.Secure.putInt(
            context.contentResolver,
            "lock_screen_allow_private_notifications",
            if (shows) 1 else 0,
        )
    }

    private suspend fun post(mode: LockScreenNotificationMode): Notification {
        val preferences = mockk<UserPreferencesRepository> {
            every { preferences } returns flowOf(UserPreferences(lockScreenNotificationMode = mode))
        }
        NotificationDispatcherImpl(context, preferences).notifyStatusChange(SHIPMENT, "DTDC")
        return shadowOf(manager).getNotification(SHIPMENT.id.value.hashCode())
    }

    private companion object {
        val SHIPMENT = Shipment(
            id = ShipmentId("one"),
            trackingNumber = TrackingNumber("D00000001"),
            courierId = CourierId("dtdc"),
            title = "Test books",
            status = CanonicalStatus.DELIVERED,
            etaEpochMillis = null,
            isFavorite = false,
            notes = null,
            lastRefreshedAtEpochMillis = null,
            lastAttemptAtEpochMillis = null,
            lastErrorCode = null,
            lastErrorMessage = null,
            contentFingerprint = null,
            createdAtEpochMillis = 0,
            updatedAtEpochMillis = 0,
            deliveredAtEpochMillis = null,
            notificationEnabled = true,
            manualDelivered = false,
        )
    }
}
