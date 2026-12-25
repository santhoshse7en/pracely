package com.pracely.core.notification

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** What Android itself lets Pracely post, whatever the in-app switch says. */
enum class SystemNotifications {
    ALLOWED,

    /** One of the two channels is switched off. */
    PARTLY_BLOCKED,
    BLOCKED,
}

class NotificationAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun current(): SystemNotifications {
        val manager = NotificationManagerCompat.from(context)
        // A channel that doesn't exist yet can't have been switched off.
        val blockedChannels = CHANNELS.count { id ->
            manager.getNotificationChannelCompat(id)?.importance == NotificationManagerCompat.IMPORTANCE_NONE
        }
        return when {
            !manager.areNotificationsEnabled() || blockedChannels == CHANNELS.size -> SystemNotifications.BLOCKED
            blockedChannels > 0 -> SystemNotifications.PARTLY_BLOCKED
            else -> SystemNotifications.ALLOWED
        }
    }

    private companion object {
        val CHANNELS = listOf(
            NotificationDispatcherImpl.CHANNEL_DELIVERY,
            NotificationDispatcherImpl.CHANNEL_EXCEPTIONS,
        )
    }
}
