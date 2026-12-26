package com.pracely.android.feature.packages

import com.pracely.domain.model.Shipment
import com.pracely.domain.model.ShipmentDetail
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import com.pracely.domain.result.Outcome
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Something the user just did to a package in a list that Undo can take back. */
sealed interface PackageUndo {
    val shipment: Shipment

    data class Deleted(val detail: ShipmentDetail) : PackageUndo {
        override val shipment: Shipment get() = detail.shipment
    }

    /** [shipment] as it was before being marked. */
    data class MarkedDelivered(override val shipment: Shipment) : PackageUndo

    /** [shipment] as it was before being archived. */
    data class Archived(override val shipment: Shipment) : PackageUndo
}

/** What a package's row can do, the same on Home and in All packages. */
class PackageActions @Inject constructor(
    private val readRepository: ShipmentReadRepository,
    private val writeRepository: ShipmentWriteRepository,
) {

    /** Each change the screen should offer to undo. */
    private val _undoOffers = MutableSharedFlow<PackageUndo>()
    val undoOffers: SharedFlow<PackageUndo> = _undoOffers.asSharedFlow()

    suspend fun rename(shipment: Shipment, title: String?) {
        writeRepository.updateTitle(shipment.id, title?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun toggleFavorite(shipment: Shipment) {
        writeRepository.setFavorite(shipment.id, !shipment.isFavorite)
    }

    suspend fun markDelivered(shipment: Shipment) {
        if (writeRepository.markDeliveredLocally(shipment.id) is Outcome.Success) {
            _undoOffers.emit(PackageUndo.MarkedDelivered(shipment))
        }
    }

    suspend fun toggleArchived(shipment: Shipment) {
        if (shipment.archivedAtEpochMillis != null) {
            writeRepository.unarchiveShipment(shipment.id)
        } else if (writeRepository.archiveShipment(shipment.id) is Outcome.Success) {
            _undoOffers.emit(PackageUndo.Archived(shipment))
        }
    }

    suspend fun delete(shipment: Shipment) {
        // Captured first: deleting the row also removes its timeline.
        val detail = readRepository.observeShipmentDetail(shipment.id).first()
        writeRepository.deleteShipment(shipment.id)
        detail?.let { _undoOffers.emit(PackageUndo.Deleted(it)) }
    }

    suspend fun undo(change: PackageUndo) {
        when (change) {
            is PackageUndo.Deleted -> writeRepository.importShipmentDetails(listOf(change.detail))
            is PackageUndo.MarkedDelivered -> writeRepository.unmarkDelivered(change.shipment.id, change.shipment)
            is PackageUndo.Archived -> writeRepository.unarchiveShipment(change.shipment.id, change.shipment)
        }
    }
}
