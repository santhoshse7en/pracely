package com.pracely.android.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.pracely.android.BuildConfig
import com.pracely.core.datastore.AutoDeletePolicy
import com.pracely.core.datastore.LockScreenNotificationMode
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.core.datastore.ThemeMode
import com.pracely.core.datastore.UserPreferences
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.core.notification.NotificationAccess
import com.pracely.core.notification.NotificationTopic
import com.pracely.core.notification.SystemNotifications
import com.pracely.core.work.ShipmentRefreshWorker
import com.pracely.domain.repository.ShipmentCounts
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class SettingsUiMessage(
    val text: String,
)

@HiltViewModel
@Suppress("TooManyFunctions") // Thin UI-intent handlers, one per user action.
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val writeRepository: ShipmentWriteRepository,
    private val readRepository: ShipmentReadRepository,
    private val backupFiles: BackupFiles,
    private val notificationAccess: NotificationAccess,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val counts: StateFlow<ShipmentCounts> = readRepository.observeCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShipmentCounts())

    val lastRefreshedAt: StateFlow<Long?> = readRepository.observeLastRefreshedAt()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _storageUsed = MutableStateFlow("Calculating…")
    val storageUsed: StateFlow<String> = _storageUsed.asStateFlow()

    private val _importPreview = MutableStateFlow<BackupPreview?>(null)
    val importPreview: StateFlow<BackupPreview?> = _importPreview.asStateFlow()

    private val _messages = Channel<SettingsUiMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val _systemNotifications = MutableStateFlow(SystemNotifications.ALLOWED)
    val systemNotifications: StateFlow<SystemNotifications> = _systemNotifications.asStateFlow()

    /** Fires when an import brought in packages worth being notified about. */
    private val _askForNotifications = Channel<Unit>(Channel.CONFLATED)
    val askForNotifications = _askForNotifications.receiveAsFlow()

    init {
        refreshStorageSize()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setRefreshPolicy(policy: RefreshPolicy) {
        viewModelScope.launch {
            preferencesRepository.setRefreshPolicy(policy)
            ShipmentRefreshWorker.applyPolicy(WorkManager.getInstance(context), policy)
        }
    }

    fun setAutoDeletePolicy(policy: AutoDeletePolicy) {
        viewModelScope.launch {
            preferencesRepository.setAutoDeletePolicy(policy)
            runAutoDelete(policy)
            refreshStorageSize()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setNotificationTopicEnabled(topic: NotificationTopic, enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationTopicEnabled(topic, enabled) }
    }

    /** Android's setting can change while Pracely is in the background, so ask on every return. */
    fun refreshSystemNotifications() {
        _systemNotifications.value = notificationAccess.current()
    }

    fun setLockScreenRedaction(redact: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLockScreenNotificationMode(
                if (redact) LockScreenNotificationMode.REDACT else LockScreenNotificationMode.SHOW_DETAILS,
            )
        }
    }

    /**
     * Saves every shipment to the file the user just created. That file already exists
     * and is empty, so the save runs to the end even when Settings closes meanwhile.
     */
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(NonCancellable + Dispatchers.IO) {
                runCatching {
                    val details = readRepository.listAllShipmentDetails()
                    val backup = buildPracelyBackup(
                        details = details,
                        appVersion = BuildConfig.VERSION_NAME.substringBefore("-"),
                    )
                    backupFiles.write(uri, backup.json)
                    details.size
                }
            }
            val message = saved.fold(
                onSuccess = { count ->
                    if (count == 1) "Backup saved with 1 shipment." else "Backup saved with $count shipments."
                },
                onFailure = { "Couldn't save backup. Try another location." },
            )
            _messages.send(SettingsUiMessage(message))
        }
    }

    /** Reads the picked file and shows what it holds before anything is imported. */
    fun openBackup(uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { backupFiles.read(uri) }.mapCatching { parsePracelyBackup(it).getOrThrow() }
            }.onSuccess { preview ->
                _importPreview.value = preview
            }.onFailure { error ->
                _messages.send(SettingsUiMessage(importErrorMessage(error)))
            }
        }
    }

    /** Our own checks explain themselves; parser and storage errors are too technical to show. */
    private fun importErrorMessage(error: Throwable): String = when (error) {
        is SerializationException -> null
        is BackupTooLargeException, is IllegalArgumentException -> error.message
        else -> null
    } ?: "Couldn't read this backup file."

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun confirmImport() {
        val preview = _importPreview.value ?: return
        viewModelScope.launch {
            when (
                val result = withContext(Dispatchers.IO) {
                    writeRepository.importShipmentDetails(preview.details)
                }
            ) {
                is Outcome.Success -> {
                    _importPreview.value = null
                    refreshStorageSize()
                    if (result.value.imported > 0 && preview.hasPackagesOnTheWay() && wantsNotifications()) {
                        _askForNotifications.send(Unit)
                    }
                    val imported = result.value.imported
                    val skipped = result.value.skippedDuplicates
                    val message = when {
                        imported == 0 && skipped > 0 ->
                            "All $skipped shipments were already on this device."
                        skipped > 0 ->
                            "Imported $imported · skipped $skipped duplicates."
                        imported == 1 -> "Imported 1 shipment."
                        else -> "Imported $imported shipments."
                    }
                    _messages.send(SettingsUiMessage(message))
                }
                is Outcome.Failure -> {
                    _messages.send(
                        SettingsUiMessage(result.error.userMessage()),
                    )
                }
            }
        }
    }

    private suspend fun wantsNotifications(): Boolean =
        preferencesRepository.preferences.first().notificationsEnabled

    fun deleteAllData() {
        viewModelScope.launch {
            writeRepository.clearAll()
            refreshStorageSize()
            _messages.send(SettingsUiMessage("All local data deleted."))
        }
    }

    private suspend fun runAutoDelete(policy: AutoDeletePolicy) {
        val days = policy.retentionDays ?: return
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)
        writeRepository.deleteCompletedOlderThan(cutoff)
    }

    private fun refreshStorageSize() {
        viewModelScope.launch {
            _storageUsed.value = withContext(Dispatchers.IO) {
                val bytes = context.getDatabasePath("pracely.db").parentFile
                    ?.listFiles { file: File -> file.name.startsWith("pracely.db") }
                    ?.sumOf { it.length() }
                    ?: 0L
                formatBytes(bytes)
            }
        }
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
        else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

private fun BackupPreview.hasPackagesOnTheWay(): Boolean = details.any { (shipment, _) ->
    !shipment.status.isTerminal && !shipment.manualDelivered && shipment.archivedAtEpochMillis == null
}
