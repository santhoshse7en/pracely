package com.pracely.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.pracely.core.R
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.displayLabel
import com.pracely.domain.model.packageDisplayTitle
import com.pracely.domain.model.packageEmoji
import com.pracely.domain.notification.FriendlyNotificationCopy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

interface NotificationDispatcher {
    fun ensureChannels()

    /**
     * Posts a milestone notification for a status change. Honors the global
     * notifications toggle, the kinds of update switched off, and the lock-screen redaction preference; no-ops when
     * the user has revoked POST_NOTIFICATIONS.
     */
    suspend fun notifyStatusChange(
        shipment: Shipment,
        courierDisplayName: String,
        locationLabel: String? = null,
    )
}

@Singleton
class NotificationDispatcherImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferencesRepository,
) : NotificationDispatcher {

    override fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DELIVERY,
                "Delivery updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_EXCEPTIONS,
                "Delivery problems",
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
    }

    @Suppress("LongMethod") // Channel + title/body + lock-screen redaction in one post.
    override suspend fun notifyStatusChange(
        shipment: Shipment,
        courierDisplayName: String,
        locationLabel: String?,
    ) {
        val prefs = userPreferences.preferences.first()
        if (!prefs.notificationsEnabled) return
        if (NotificationTopic.of(shipment.status) in prefs.mutedNotificationTopics) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        ensureChannels()
        val channel = if (shipment.status in EXCEPTION_STATUSES) CHANNEL_EXCEPTIONS else CHANNEL_DELIVERY
        val packageLabel = shipment.packageDisplayTitle()
        val packageEmoji = shipment.packageEmoji()
        val title = FriendlyNotificationCopy.title(
            status = shipment.status,
            packageEmoji = packageEmoji,
            packageLabel = packageLabel,
            locationLabel = locationLabel,
        )
        val body = FriendlyNotificationCopy.body(
            status = shipment.status,
            locationLabel = locationLabel,
        )

        // Redacted lock-screen face: no tracking number, no courier, no merchant.
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_pracely_mark)
            .setContentTitle("Package update")
            .setContentText(shipment.status.displayLabel())
            .build()

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_pracely_mark)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(detailPendingIntent(shipment.id.value))
            .setAutoCancel(true)
            .setGroup(GROUP_SHIPMENTS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .apply {
                when (prefs.lockScreenNotificationMode) {
                    LockScreenNotificationMode.REDACT ->
                        if (phoneHidesPrivateNotifications()) {
                            setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                            setPublicVersion(publicVersion)
                        } else {
                            setVisibility(NotificationCompat.VISIBILITY_SECRET)
                        }
                    LockScreenNotificationMode.SHOW_DETAILS ->
                        setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                }
            }
            .build()

        val summary = NotificationCompat.Builder(context, CHANNEL_DELIVERY)
            .setSmallIcon(R.drawable.ic_pracely_mark)
            .setContentTitle("Package update")
            .setGroup(GROUP_SHIPMENTS)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        // POST_NOTIFICATIONS can be revoked between the check above and notify().
        try {
            manager.notify(shipment.id.value.hashCode(), notification)
            manager.notify(SUMMARY_ID, summary)
        } catch (e: SecurityException) {
            Timber.d(e, "Notification permission revoked")
        }
    }

    /**
     * Android swaps in the public version only when the phone itself hides sensitive notifications.
     * On a phone that shows everything, a private notification appears in full, so the only way to
     * keep the details off the lock screen is to keep the notification off it. If the phone doesn't
     * say, assume it shows everything.
     */
    private fun phoneHidesPrivateNotifications(): Boolean = try {
        Settings.Secure.getInt(context.contentResolver, ALLOW_PRIVATE_ON_LOCK_SCREEN, 1) == 0
    } catch (e: SecurityException) {
        Timber.d(e, "Lock screen setting not readable")
        false
    }

    /**
     * Explicit launch intent carrying a pracely://shipment/{id} URI. Navigation Compose
     * resolves it via the matching navDeepLink on the detail destination. The scheme has
     * no manifest intent-filter on purpose — it is reachable only from our own notifications.
     */
    private fun detailPendingIntent(shipmentId: String): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("pracely://shipment/$shipmentId")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            } ?: return null
        return PendingIntent.getActivity(
            context,
            shipmentId.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_DELIVERY = "delivery_updates"
        const val CHANNEL_EXCEPTIONS = "exceptions"
        const val GROUP_SHIPMENTS = "com.pracely.SHIPMENT_UPDATES"
        const val SUMMARY_ID = 1_000_000

        /** Settings.Secure key; Android has no public constant for it. */
        private const val ALLOW_PRIVATE_ON_LOCK_SCREEN = "lock_screen_allow_private_notifications"

        private val EXCEPTION_STATUSES = setOf(
            CanonicalStatus.FAILED,
            CanonicalStatus.EXCEPTION,
            CanonicalStatus.DELAYED,
            CanonicalStatus.LOST,
            CanonicalStatus.ATTEMPT_MISSED,
        )
    }
}
