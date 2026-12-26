package com.pracely.core.notification

import android.app.NotificationManager
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.pracely.core.datastore.UserPreferencesRepositoryImpl
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Which updates still reach the user after they switch some kinds off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationTopicTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val posted = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val preferences by lazy {
        UserPreferencesRepositoryImpl(
            PreferenceDataStoreFactory.create { folder.root.resolve("test.preferences_pb") },
        )
    }
    private val dispatcher by lazy { NotificationDispatcherImpl(context, preferences) }

    @Test
    fun everyStatusThatNotifies_belongsToExactlyOneTopic() {
        val notifying = NotificationPolicy.NOTIFY_ON + NotificationPolicy.LOCATION_NOTIFY
        assertEquals(notifying.toList().sorted(), NotificationTopic.entries.flatMap { it.statuses }.sorted())
        assertNull(NotificationTopic.of(CanonicalStatus.CREATED))
    }

    @Test
    fun allKindsAreOnUntilSwitchedOff() = runTest {
        assertEquals(emptySet<NotificationTopic>(), preferences.preferences.first().mutedNotificationTopics)
        dispatcher.notifyStatusChange(shipment(CanonicalStatus.PICKED_UP), "Delhivery")
        assertEquals(PACKAGE_AND_SUMMARY, posted.size())
    }

    @Test
    fun aKindSwitchedOff_isSilent_andOthersStillArrive() = runTest {
        preferences.setNotificationTopicEnabled(NotificationTopic.PICKED_UP, enabled = false)

        dispatcher.notifyStatusChange(shipment(CanonicalStatus.PICKED_UP), "Delhivery")
        assertEquals(0, posted.size())

        dispatcher.notifyStatusChange(shipment(CanonicalStatus.DELIVERED), "Delhivery")
        assertEquals(PACKAGE_AND_SUMMARY, posted.size())
    }

    @Test
    fun switchingAKindBackOn_restoresIt() = runTest {
        preferences.setNotificationTopicEnabled(NotificationTopic.PROBLEMS, enabled = false)
        preferences.setNotificationTopicEnabled(NotificationTopic.RETURNS, enabled = false)
        preferences.setNotificationTopicEnabled(NotificationTopic.PROBLEMS, enabled = true)
        assertEquals(
            setOf(NotificationTopic.RETURNS),
            preferences.preferences.first().mutedNotificationTopics,
        )
    }

    private fun shipment(status: CanonicalStatus) = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId.Delhivery,
        title = null,
        status = status,
        etaEpochMillis = null,
        isFavorite = false,
        notes = null,
        lastRefreshedAtEpochMillis = null,
        lastAttemptAtEpochMillis = null,
        lastErrorCode = null,
        lastErrorMessage = null,
        contentFingerprint = null,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        deliveredAtEpochMillis = null,
        notificationEnabled = true,
        manualDelivered = false,
    )

    private companion object {
        const val PACKAGE_AND_SUMMARY = 2
    }
}
