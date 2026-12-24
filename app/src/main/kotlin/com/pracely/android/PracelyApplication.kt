package com.pracely.android

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.core.notification.NotificationDispatcher
import com.pracely.core.work.ShipmentRefreshWorker
import com.pracely.domain.repository.ShipmentWriteRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class PracelyApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var notificationDispatcher: NotificationDispatcher

    @Inject lateinit var preferencesRepository: UserPreferencesRepository

    @Inject lateinit var writeRepository: ShipmentWriteRepository

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        // Default until MainActivity applies the user's ThemeMode preference.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(RedactingTree())
        }
        org.maplibre.android.MapLibre.getInstance(this)
        notificationDispatcher.ensureChannels()
        applicationScope.launch {
            val prefs = preferencesRepository.preferences.first()
            ShipmentRefreshWorker.applyPolicy(
                WorkManager.getInstance(this@PracelyApplication),
                prefs.refreshPolicy,
            )
            prefs.autoDeletePolicy.retentionDays?.let { days ->
                val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)
                writeRepository.deleteCompletedOlderThan(cutoff)
            }
        }
    }
}

/**
 * Release tree that drops verbose logs. Extend to scrub PII when business logging lands.
 */
private class RedactingTree : Timber.Tree() {
    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority < android.util.Log.INFO) return
        // Intentionally minimal — never log tracking numbers.
    }
}
