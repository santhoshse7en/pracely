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
import com.pracely.core.notification.NotificationAccess
import com.pracely.core.notification.SystemNotifications
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File

/** What Settings says about notifications, and when it asks for them. */
class SettingsNotificationsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = mutableListOf<SettingsViewModel>()

    /** Work left on Dispatchers.IO would otherwise come back to Main after the rule has reset it. */
    @After
    fun finishBackgroundWork() = runBlocking {
        viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() }
    }

    private val uri = mockk<Uri>()
    private val access = mockk<NotificationAccess>()
    private val preferences = FakeUserPreferencesRepository()
    private var backup = ByteArray(0)

    private fun viewModel(): SettingsViewModel {
        val resolver = mockk<ContentResolver> {
            every { openInputStream(uri) } answers { ByteArrayInputStream(backup) }
        }
        val context = mockk<Context> {
            every { getDatabasePath(any()) } returns File("/nonexistent/pracely.db")
            every { contentResolver } returns resolver
        }
        return SettingsViewModel(
            context = context,
            preferencesRepository = preferences,
            writeRepository = FakeShipmentWriteRepository(),
            readRepository = FakeShipmentReadRepository(),
            backupFiles = BackupFiles(context),
            notificationAccess = access,
        ).also { viewModels += it }
    }

    @Test
    fun returningToSettings_showsWhatAndroidAllowsNow() = runTest {
        val vm = viewModel()
        every { access.current() } returns SystemNotifications.BLOCKED
        vm.refreshSystemNotifications()
        assertEquals(SystemNotifications.BLOCKED, vm.systemNotifications.value)

        every { access.current() } returns SystemNotifications.ALLOWED
        vm.refreshSystemNotifications()
        assertEquals(SystemNotifications.ALLOWED, vm.systemNotifications.value)
    }

    @Test
    fun importingAPackageOnItsWay_asksForNotifications() = runTest {
        val vm = viewModel()
        vm.askForNotifications.test {
            vm.import(shipment(CanonicalStatus.IN_TRANSIT))
            awaitItem()
        }
    }

    @Test
    fun importingOnlyFinishedPackages_doesNotAsk() = runTest {
        val vm = viewModel()
        vm.askForNotifications.test {
            vm.import(shipment(CanonicalStatus.DELIVERED))
            expectNoEvents()
        }
    }

    @Test
    fun importing_whenDeliveryUpdatesAreOff_doesNotAsk() = runTest {
        preferences.preferences.value = preferences.preferences.value.copy(notificationsEnabled = false)
        val vm = viewModel()
        vm.askForNotifications.test {
            vm.import(shipment(CanonicalStatus.IN_TRANSIT))
            expectNoEvents()
        }
    }

    /** Runs the whole import, up to the message the user reads. */
    private suspend fun SettingsViewModel.import(shipment: Shipment) {
        backup = buildPracelyBackup(listOf(ShipmentDetail(shipment, emptyList())), appVersion = "1.0.0")
            .json.encodeToByteArray()
        openBackup(uri)
        withContext(Dispatchers.Default) {
            withTimeout(5_000) { importPreview.first { it != null } }
            confirmImport()
            withTimeout(5_000) { messages.first() }
        }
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
}
