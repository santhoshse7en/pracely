package com.pracely.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.pracely.core.notification.NotificationTopic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * How often WorkManager should check active shipments in the background.
 * Legacy stored names (FREQUENT / BALANCED / BATTERY) map via [parse].
 */
enum class RefreshPolicy {
    EVERY_15_MIN,
    EVERY_30_MIN,
    HOURLY,
    MANUAL,
    ;

    val label: String
        get() = when (this) {
            EVERY_15_MIN -> "15 min"
            EVERY_30_MIN -> "30 min"
            HOURLY -> "1 hr"
            MANUAL -> "Manual"
        }

    val shortLabel: String
        get() = when (this) {
            EVERY_15_MIN -> "15m"
            EVERY_30_MIN -> "30m"
            HOURLY -> "1h"
            MANUAL -> "Manual"
        }

    /** Null means background refresh is off. */
    val intervalMinutes: Long?
        get() = when (this) {
            EVERY_15_MIN -> 15L
            EVERY_30_MIN -> 30L
            HOURLY -> 60L
            MANUAL -> null
        }

    companion object {
        fun parse(raw: String?): RefreshPolicy = when (raw) {
            "FREQUENT", "EVERY_15_MIN" -> EVERY_15_MIN
            "BATTERY", "HOURLY" -> HOURLY
            "MANUAL" -> MANUAL
            "BALANCED", "EVERY_30_MIN" -> EVERY_30_MIN
            else -> EVERY_30_MIN
        }
    }
}

enum class LockScreenNotificationMode { SHOW_DETAILS, REDACT }

/**
 * How long completed deliveries stay on this device before auto-deletion.
 * Default [NEVER] keeps history forever — local-first, user-controlled.
 */
enum class AutoDeletePolicy {
    NEVER,
    DAYS_30,
    DAYS_90,
    YEAR_1,
    ;

    val label: String
        get() = when (this) {
            NEVER -> "Never"
            DAYS_30 -> "30 days"
            DAYS_90 -> "90 days"
            YEAR_1 -> "1 year"
        }

    val shortLabel: String
        get() = when (this) {
            NEVER -> "Never"
            DAYS_30 -> "30d"
            DAYS_90 -> "90d"
            YEAR_1 -> "1y"
        }

    /** Null means never auto-delete. */
    val retentionDays: Long?
        get() = when (this) {
            NEVER -> null
            DAYS_30 -> 30L
            DAYS_90 -> 90L
            YEAR_1 -> 365L
        }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val refreshPolicy: RefreshPolicy = RefreshPolicy.EVERY_30_MIN,
    val autoDeletePolicy: AutoDeletePolicy = AutoDeletePolicy.NEVER,
    val notificationsEnabled: Boolean = true,
    /** Kinds of update the user switched off. Stored this way so a new kind starts on. */
    val mutedNotificationTopics: Set<NotificationTopic> = emptySet(),
    val lockScreenNotificationMode: LockScreenNotificationMode =
        LockScreenNotificationMode.REDACT,
)

/**
 * Typed DataStore access for user preferences.
 */
interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setRefreshPolicy(policy: RefreshPolicy)
    suspend fun setAutoDeletePolicy(policy: AutoDeletePolicy)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setNotificationTopicEnabled(topic: NotificationTopic, enabled: Boolean)
    suspend fun setLockScreenNotificationMode(mode: LockScreenNotificationMode)

    /** When Play's rating card was last requested; null if never. */
    suspend fun lastReviewPromptAt(): Long?
    suspend fun setLastReviewPromptAt(epochMillis: Long)
}

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            refreshPolicy = RefreshPolicy.parse(prefs[Keys.REFRESH]),
            autoDeletePolicy = prefs[Keys.AUTO_DELETE]?.let {
                runCatching { AutoDeletePolicy.valueOf(it) }.getOrNull()
            } ?: AutoDeletePolicy.NEVER,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            mutedNotificationTopics = prefs[Keys.MUTED_TOPICS].orEmpty().let { muted ->
                NotificationTopic.entries.filterTo(mutableSetOf()) { it.name in muted }
            },
            lockScreenNotificationMode = prefs[Keys.LOCK_SCREEN]?.let {
                runCatching { LockScreenNotificationMode.valueOf(it) }.getOrNull()
            } ?: LockScreenNotificationMode.REDACT,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setRefreshPolicy(policy: RefreshPolicy) {
        dataStore.edit { it[Keys.REFRESH] = policy.name }
    }

    override suspend fun setAutoDeletePolicy(policy: AutoDeletePolicy) {
        dataStore.edit { it[Keys.AUTO_DELETE] = policy.name }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    override suspend fun setNotificationTopicEnabled(topic: NotificationTopic, enabled: Boolean) {
        dataStore.edit { prefs ->
            val muted = prefs[Keys.MUTED_TOPICS].orEmpty()
            prefs[Keys.MUTED_TOPICS] = if (enabled) muted - topic.name else muted + topic.name
        }
    }

    override suspend fun setLockScreenNotificationMode(mode: LockScreenNotificationMode) {
        dataStore.edit { it[Keys.LOCK_SCREEN] = mode.name }
    }

    override suspend fun lastReviewPromptAt(): Long? =
        dataStore.data.first()[Keys.LAST_REVIEW_PROMPT]

    override suspend fun setLastReviewPromptAt(epochMillis: Long) {
        dataStore.edit { it[Keys.LAST_REVIEW_PROMPT] = epochMillis }
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val REFRESH = stringPreferencesKey("refresh_policy")
        val AUTO_DELETE = stringPreferencesKey("auto_delete_policy")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val MUTED_TOPICS = stringSetPreferencesKey("muted_notification_topics")
        val LOCK_SCREEN = stringPreferencesKey("lock_screen_notification_mode")
        val LAST_REVIEW_PROMPT = longPreferencesKey("last_review_prompt_at")
    }
}
