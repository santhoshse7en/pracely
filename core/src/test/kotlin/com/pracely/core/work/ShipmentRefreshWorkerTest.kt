package com.pracely.core.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.RefreshOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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

    private fun buildWorker(
        results: List<Pair<ShipmentId, RefreshOutcome>>,
    ): ShipmentRefreshWorker {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val coordinator = object : RefreshCoordinator {
            override suspend fun refreshShipment(
                id: ShipmentId,
                minFreshnessMillis: Long,
            ): RefreshOutcome = RefreshOutcome.Skipped

            override suspend fun refreshActiveShipments(
                minFreshnessMillis: Long,
            ): List<Pair<ShipmentId, RefreshOutcome>> = results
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
