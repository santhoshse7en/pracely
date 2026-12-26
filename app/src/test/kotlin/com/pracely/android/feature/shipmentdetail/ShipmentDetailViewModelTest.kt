package com.pracely.android.feature.shipmentdetail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pracely.android.feature.review.ReviewPrompter
import com.pracely.android.testing.FakeShipmentReadRepository
import com.pracely.android.testing.FakeShipmentWriteRepository
import com.pracely.android.testing.FakeUserPreferencesRepository
import com.pracely.android.testing.MainDispatcherRule
import com.pracely.android.testing.RecordingRefreshCoordinator
import com.pracely.core.notification.NotificationAccess
import com.pracely.core.notification.SystemNotifications
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.CourierId
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.model.ShipmentId
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import com.pracely.domain.result.RefreshOutcome
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShipmentDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val readRepository = FakeShipmentReadRepository()
    private val writeRepository = FakeShipmentWriteRepository()
    private val coordinator = RecordingRefreshCoordinator()
    private val preferences = FakeUserPreferencesRepository()
    private val access = mockk<NotificationAccess>()
    private val registry = DefaultCourierRegistry(listOf(DelhiveryCourierProvider()))

    private fun viewModel() = ShipmentDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("shipmentId" to "s1")),
        readRepository = readRepository,
        writeRepository = writeRepository,
        refreshCoordinator = coordinator,
        courierRegistry = registry,
        reviewPrompter = ReviewPrompter(readRepository, FakeUserPreferencesRepository()),
        preferencesRepository = preferences,
        notificationAccess = access,
    )

    @Test
    fun openingScreen_refreshesOnlyWhenStale() = runTest {
        viewModel()
        assertEquals(
            listOf(ShipmentId("s1") to RefreshCoordinator.DETAIL_STALE_TTL_MS),
            coordinator.singleRefreshes,
        )
    }

    @Test
    fun aPackageThatNoLongerExists_isReportedMissing() = runTest {
        assertTrue(viewModel().isMissing.first { it })
    }

    @Test
    fun manualRefresh_alwaysForcesNetwork() = runTest {
        val vm = viewModel()
        vm.refresh()
        assertEquals(RefreshCoordinator.FORCE, coordinator.singleRefreshes.last().second)
    }

    @Test
    fun failedRefresh_surfacesUserMessage() = runTest {
        val vm = viewModel()
        coordinator.nextOutcome = RefreshOutcome.Failed(DomainError.Network("offline"))
        vm.refresh()
        assertNotNull(vm.uiState.value.message)
        vm.consumeMessage()
        assertEquals(null, vm.uiState.value.message)
    }

    @Test
    fun failedCheckOnOpening_leavesItToTheNotice() = runTest {
        coordinator.nextOutcome = RefreshOutcome.Failed(DomainError.Network("offline"))
        assertEquals(null, viewModel().uiState.value.message)
    }

    @Test
    fun websiteUrl_comesFromTheRegisteredProvider() = runTest {
        readRepository.detailFlow.value = ShipmentDetail(shipment(), events = emptyList())
        val vm = viewModel()
        // detail is WhileSubscribed; await the first real emission before reading .value.
        vm.detail.first { it != null }
        assertEquals(
            "https://www.delhivery.com/track-v2/package/123456789012",
            vm.websiteUrl(),
        )
    }

    @Test
    fun updateNotes_failure_isShown() = runTest {
        val vm = viewModel()
        vm.updateNotes("Leave at the gate")
        assertEquals(listOf(ShipmentId("s1") to "Leave at the gate"), writeRepository.noteChanges)
        assertEquals(null, vm.uiState.value.message)

        writeRepository.updateNotesResult = Outcome.Failure(DomainError.Validation("Couldn't save"))
        vm.updateNotes("Leave at the gate")
        assertEquals("Couldn't save", vm.uiState.value.message)
    }

    @Test
    fun notificationSwitch_changesOnlyThisPackage() = runTest {
        val vm = viewModel()
        vm.setNotificationsEnabled(false)
        assertEquals(listOf(ShipmentId("s1") to false), writeRepository.notificationChanges)
    }

    @Test
    fun notificationBlock_saysWhichSettingStopsThem() = runTest {
        every { access.current() } returns SystemNotifications.BLOCKED
        val vm = viewModel()

        vm.notificationBlock.test {
            assertEquals(NotificationBlock.NONE, awaitItem())
            vm.refreshSystemNotifications()
            assertEquals(NotificationBlock.BLOCKED_BY_ANDROID, awaitItem())
            preferences.preferences.value = preferences.preferences.value.copy(notificationsEnabled = false)
            assertEquals(NotificationBlock.OFF_IN_SETTINGS, awaitItem())
        }
    }

    @Test
    fun notificationSwitch_isOnlyOfferedWhilePracelyStillChecksThePackage() {
        val moving = shipment().copy(status = CanonicalStatus.IN_TRANSIT)
        assertTrue(canStillNotify(moving, websiteOnly = false))
        assertFalse(canStillNotify(moving, websiteOnly = true))
        assertFalse(canStillNotify(moving.copy(status = CanonicalStatus.DELIVERED), websiteOnly = false))
        assertFalse(canStillNotify(moving.copy(archivedAtEpochMillis = 1L), websiteOnly = false))
    }

    @Test
    fun changeCourier_savesItAndAsksTheNewCourierRightAway() = runTest {
        val vm = viewModel()
        vm.changeCourier(CourierId.Ekart)

        assertEquals(listOf(ShipmentId("s1") to CourierId.Ekart), writeRepository.courierChanges)
        assertEquals(ShipmentId("s1") to RefreshCoordinator.FORCE, coordinator.singleRefreshes.last())
    }

    @Test
    fun changeCourier_refused_explainsWhyAndDoesNotRefresh() = runTest {
        val vm = viewModel()
        val refreshesBefore = coordinator.singleRefreshes.size
        writeRepository.changeCourierResult = Outcome.Failure(DomainError.Validation("Already tracking"))

        vm.changeCourier(CourierId.Ekart)

        assertEquals("Already tracking", vm.uiState.value.message)
        assertEquals(refreshesBefore, coordinator.singleRefreshes.size)
    }

    @Test
    fun unmarkDelivered_asksTheCourierWhereThePackageReallyIs() = runTest {
        val vm = viewModel()
        vm.unmarkDelivered()

        assertEquals(listOf(ShipmentId("s1") to null), writeRepository.unmarkedDelivered)
        assertEquals(ShipmentId("s1") to RefreshCoordinator.FORCE, coordinator.singleRefreshes.last())
    }

    @Test
    fun continueTrackingSuccessor_adoptsAndClearsHandoffWhenActive() = runTest {
        val old = shipment().copy(
            status = CanonicalStatus.REROUTED,
            successorTrackingNumber = TrackingNumber("10000000001"),
        )
        readRepository.detailFlow.value = ShipmentDetail(old, events = emptyList())
        writeRepository.onAdopt = {
            readRepository.detailFlow.value = ShipmentDetail(
                old.copy(
                    trackingNumber = TrackingNumber("10000000001"),
                    previousTrackingNumber = TrackingNumber("123456789012"),
                    successorTrackingNumber = null,
                    status = CanonicalStatus.IN_TRANSIT,
                ),
                events = emptyList(),
            )
        }
        coordinator.nextOutcome = RefreshOutcome.Updated(statusChanged = true)
        val vm = viewModel()
        vm.detail.first { it != null }
        vm.continueTrackingSuccessor()
        advanceUntilIdle()
        assertEquals(listOf(ShipmentId("s1")), writeRepository.adoptCalls)
        assertEquals(RedirectHandoffPhase.None, vm.uiState.value.redirectPhase)
    }

    @Test
    fun continueTrackingSuccessor_notFound_entersWaitingPhase() = runTest {
        val old = shipment().copy(
            status = CanonicalStatus.REROUTED,
            successorTrackingNumber = TrackingNumber("10000000001"),
        )
        readRepository.detailFlow.value = ShipmentDetail(old, events = emptyList())
        writeRepository.onAdopt = {
            readRepository.detailFlow.value = ShipmentDetail(
                old.copy(
                    trackingNumber = TrackingNumber("10000000001"),
                    previousTrackingNumber = TrackingNumber("123456789012"),
                    successorTrackingNumber = null,
                    status = CanonicalStatus.UNKNOWN,
                ),
                events = emptyList(),
            )
        }
        coordinator.nextOutcome = RefreshOutcome.Failed(DomainError.NotFound("not active"))
        val vm = viewModel()
        vm.detail.first { it != null }
        vm.continueTrackingSuccessor()
        advanceUntilIdle()
        assertEquals(RedirectHandoffPhase.Waiting, vm.uiState.value.redirectPhase)
        assertEquals("10000000001", vm.uiState.value.redirectTrackingNumber)
        assertTrue(writeRepository.adoptCalls.isNotEmpty())
    }

    private fun shipment() = Shipment(
        id = ShipmentId("s1"),
        trackingNumber = TrackingNumber("123456789012"),
        courierId = CourierId.Delhivery,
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
