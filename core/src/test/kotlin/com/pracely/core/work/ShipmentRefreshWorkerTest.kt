package com.pracely.core.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.pracely.core.datastore.RefreshPolicy
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShipmentRefreshWorkerTest {

    @Test
    fun successfulBatch_returnsSuccess() {
        val worker = buildWorker(
            results = listOf(
                ShipmentId("a") to RefreshOutcome.Updated(statusChanged = false),
                ShipmentId("b") to RefreshOutcome.Skipped,
            ),
        )
        val result = runBlocking { worker.doWork() }
        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun allNetworkFailures_requestRetry() {
        val worker = buildWorker(
            results = listOf(
                ShipmentId("a") to RefreshOutcome.Failed(DomainError.Network("offline")),
                ShipmentId("b") to RefreshOutcome.Failed(DomainError.Network("offline")),
            ),
        )
        val result = runBlocking { worker.doWork() }
        assertTrue(result is ListenableWorker.Result.Retry)
    }

    @Test
    fun perShipmentFailures_doNotRetryTheWholeBatch() {
        val worker = buildWorker(
            results = listOf(
                ShipmentId("a") to RefreshOutcome.Failed(DomainError.NotFound("gone")),
                ShipmentId("b") to RefreshOutcome.Updated(statusChanged = true),
            ),
        )
        val result = runBlocking { worker.doWork() }
        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun reapplyingThePolicyOnAppStart_keepsTheExistingJob() {
        val workManager = testWorkManager()
        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.EVERY_30_MIN)
        val first = workManager.refreshJob()

        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.EVERY_30_MIN)

        assertEquals(first.id, workManager.refreshJob().id)
    }

    @Test
    fun changingThePolicy_updatesTheInterval() {
        val workManager = testWorkManager()
        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.EVERY_30_MIN)

        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.HOURLY)

        assertEquals(
            TimeUnit.HOURS.toMillis(1),
            workManager.refreshJob().periodicityInfo?.repeatIntervalMillis,
        )
    }

    @Test
    fun leavingManual_schedulesRefreshAgain() {
        val workManager = testWorkManager()
        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.EVERY_30_MIN)
        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.MANUAL)
        assertEquals(WorkInfo.State.CANCELLED, workManager.refreshJob().state)

        ShipmentRefreshWorker.applyPolicy(workManager, RefreshPolicy.EVERY_15_MIN)

        assertEquals(WorkInfo.State.ENQUEUED, workManager.refreshJob().state)
    }

    @Test
    fun cancelledRun_isNotReportedAsRetry() {
        val worker = buildWorker { throw CancellationException("stopped") }
        assertThrows(CancellationException::class.java) {
            runBlocking { worker.doWork() }
        }
    }

    private fun testWorkManager(): WorkManager {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        return WorkManager.getInstance(context)
    }

    private fun WorkManager.refreshJob(): WorkInfo =
        getWorkInfosForUniqueWork(ShipmentRefreshWorker.UNIQUE_NAME).get().single()

    private fun buildWorker(
        results: List<Pair<ShipmentId, RefreshOutcome>>,
    ): ShipmentRefreshWorker = buildWorker { results }

    private fun buildWorker(
        refresh: () -> List<Pair<ShipmentId, RefreshOutcome>>,
    ): ShipmentRefreshWorker {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val coordinator = object : RefreshCoordinator {
            override suspend fun refreshShipment(
                id: ShipmentId,
                minFreshnessMillis: Long,
            ): RefreshOutcome = RefreshOutcome.Skipped

            override suspend fun refreshActiveShipments(
                minFreshnessMillis: Long,
            ): List<Pair<ShipmentId, RefreshOutcome>> = refresh()
        }
        return TestListenableWorkerBuilder<ShipmentRefreshWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker = ShipmentRefreshWorker(appContext, workerParameters, coordinator)
                },
            )
            .build()
    }
}
