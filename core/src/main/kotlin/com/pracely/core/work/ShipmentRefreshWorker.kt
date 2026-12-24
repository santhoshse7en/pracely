package com.pracely.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.RefreshOutcome
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/**
 * Periodic battery-aware refresh of active shipments.
 *
 * Doze/App Standby: WorkManager batches runs into maintenance windows on its own —
 * the configured period is a floor, not a guarantee, which matches the product
 * contract ("periodic, not real-time"). WorkManager also persists periodic work
 * across reboots, so no boot receiver or RECEIVE_BOOT_COMPLETED permission is needed.
 */
@HiltWorker
class ShipmentRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val refreshCoordinator: RefreshCoordinator,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val results = try {
            refreshCoordinator.refreshActiveShipments(
                minFreshnessMillis = RefreshCoordinator.BACKGROUND_MIN_INTERVAL_MS,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return Result.retry()
        }

        // Retry only when every attempted refresh failed with a network error —
        // that suggests a transient connectivity problem, not per-shipment issues.
        val attempted = results.map { it.second }.filter { it !is RefreshOutcome.Skipped }
        val allNetworkFailures = attempted.isNotEmpty() && attempted.all {
            it is RefreshOutcome.Failed && it.error is DomainError.Network
        }
        return if (allNetworkFailures) Result.retry() else Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "pracely_shipment_refresh"

        /**
         * Runs on every app start, including when WorkManager starts the process to run
         * this very job. UPDATE leaves a running job alone and keeps its schedule.
         */
        fun applyPolicy(workManager: WorkManager, policy: RefreshPolicy) {
            val minutes = policy.intervalMinutes
            if (minutes == null) {
                workManager.cancelUniqueWork(UNIQUE_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<ShipmentRefreshWorker>(minutes, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build(),
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
