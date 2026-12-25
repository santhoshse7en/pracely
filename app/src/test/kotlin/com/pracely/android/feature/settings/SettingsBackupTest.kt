package com.pracely.android.feature.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.FakeUserPreferencesRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.ShipmentReadRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Export and import, from the file the user picked to the message they read. */
class SettingsBackupTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = mutableListOf<SettingsViewModel>()

    /** Work left on Dispatchers.IO would otherwise come back to Main after the rule has reset it. */
    @After
    fun finishBackgroundWork() = runBlocking {
        viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() }
    }

    private val uri = mockk<Uri>()
    private val readRepository = FakeShipmentReadRepository()

    /** What is on disk behind [uri]. */
    private var disk = ByteArray(0)
    private val written = CompletableDeferred<Unit>()

    private val resolver = mockk<ContentResolver> {
        every { openOutputStream(uri, any()) } answers { fileOutput() }
        every { openInputStream(uri) } answers { ByteArrayInputStream(disk) }
    }

    private fun fileOutput() = object : ByteArrayOutputStream() {
        override fun close() {
            disk = toByteArray()
            written.complete(Unit)
        }
    }

    private fun viewModel(repository: ShipmentReadRepository = readRepository): SettingsViewModel {
        val context = mockk<Context> {
            every { getDatabasePath(any()) } returns File("/nonexistent/pracely.db")
            every { contentResolver } returns resolver
        }
        return SettingsViewModel(
            context = context,
            preferencesRepository = FakeUserPreferencesRepository(),
            writeRepository = FakeShipmentWriteRepository(),
            readRepository = repository,
            backupFiles = BackupFiles(context),
            notificationAccess = mockk(),
        ).also { viewModels += it }
    }

    @Test
    fun export_writesARestorableFile_andSaysHowMuchIsInIt() = runTest {
        readRepository.detailFlow.value = ShipmentDetail(shipment(), emptyList())
        val vm = viewModel()
        vm.messages.test {
            vm.exportBackup(uri)
            assertEquals("Backup saved with 1 shipment.", awaitItem().text)
        }
        assertEquals(1, parsePracelyBackup(disk.decodeToString()).getOrThrow().shipmentCount)
    }

    @Test
    fun export_thatCannotOpenTheFile_isReported() = runTest {
        every { resolver.openOutputStream(uri, any()) } returns null
        assertExportFails()
    }

    @Test
    fun export_thatRunsOutOfSpace_isReported() = runTest {
        every { resolver.openOutputStream(uri, any()) } returns object : OutputStream() {
            override fun write(b: Int) = throw IOException("No space left on device")
        }
        assertExportFails()
    }

    @Test
    fun export_thatDidNotReachTheDisk_isReported() = runTest {
        every { resolver.openOutputStream(uri, any()) } returns ByteArrayOutputStream()
        assertExportFails()
    }

    @Test
    fun export_finishesAfterLeavingSettings() = runTest {
        val loading = CompletableDeferred<Unit>()
        val slowRepository = object : ShipmentReadRepository by readRepository {
            override suspend fun listAllShipmentDetails(): List<ShipmentDetail> {
                loading.await()
                return listOf(ShipmentDetail(shipment(), emptyList()))
            }
        }
        val vm = viewModel(slowRepository)
        vm.exportBackup(uri)
        vm.viewModelScope.cancel()
        loading.complete(Unit)

        withContext(Dispatchers.Default) { withTimeout(5_000) { written.await() } }
        assertEquals(1, parsePracelyBackup(disk.decodeToString()).getOrThrow().shipmentCount)
    }

    @Test
    fun import_previewsTheBackup() = runTest {
        val details = listOf(ShipmentDetail(shipment(), emptyList()))
        disk = buildPracelyBackup(details, appVersion = "1.0.0").json.encodeToByteArray()
        val vm = viewModel()
        vm.openBackup(uri)
        val preview = withContext(Dispatchers.Default) {
            withTimeout(5_000) { vm.importPreview.first { it != null } }
        }
        assertEquals(1, preview?.shipmentCount)
    }

    @Test
    fun import_ofAnEmptyFile_isReported() = runTest {
        assertImportFails("Backup file is empty.")
    }

    @Test
    fun import_ofAnotherKindOfFile_isReportedInPlainWords() = runTest {
        disk = "just some notes".encodeToByteArray()
        assertImportFails("Couldn't read this backup file.")
    }

    @Test
    fun import_ofAHugeFile_isRefused() = runTest {
        disk = ByteArray(BackupFiles.MAX_IMPORT_BYTES + 1) { ' '.code.toByte() }
        assertImportFails("This file is too large to be a Pracely backup.")
    }

    @Test
    fun import_thatCannotOpenTheFile_isReported() = runTest {
        every { resolver.openInputStream(uri) } returns null
        assertImportFails("Couldn't read this backup file.")
    }

    private suspend fun assertExportFails() {
        val vm = viewModel()
        vm.messages.test {
            vm.exportBackup(uri)
            assertEquals("Couldn't save backup. Try another location.", awaitItem().text)
        }
    }

    private suspend fun assertImportFails(message: String) {
        val vm = viewModel()
        vm.messages.test {
            vm.openBackup(uri)
            assertEquals(message, awaitItem().text)
        }
        assertNull(vm.importPreview.value)
    }

    private fun shipment() = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId("delhivery"),
        title = null,
        status = CanonicalStatus.IN_TRANSIT,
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
}
