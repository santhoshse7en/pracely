package com.pracely.domain.arrivals

import com.pracely.domain.copy.Arrival
import com.pracely.domain.copy.ArrivalCopy
import com.pracely.domain.copy.HomeCardCopy
import com.pracely.domain.model.CanonicalStatus
import com.pracely.domain.model.Shipment
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The parts of the board, in the order they are shown. */
enum class ArrivalGroup(val title: String) {
    OUT_FOR_DELIVERY("Out for delivery"),
    NEEDS_ATTENTION("Needs attention"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    LATER("Later"),
    NO_DATE("No date yet"),
    GOING_BACK("Going back"),
}

data class ArrivalSection(
    val group: ArrivalGroup,
    val shipments: List<Shipment>,
)

/**
 * Packages still on their way, grouped by when they arrive. Only the courier's own date
 * decides the day; a package without one says so instead of getting a guess.
 */
object ArrivalBoard {

    fun build(
        shipments: List<Shipment>,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ArrivalSection> {
        val byGroup = shipments
            .filter { it.isOnTheWay() }
            .groupBy { groupOf(it.status, it.etaEpochMillis, nowEpochMillis, zone) }
        return ArrivalGroup.entries.mapNotNull { group ->
            byGroup[group]?.let { ArrivalSection(group, it.sortedWith(soonestThenNewest)) }
        }
    }

    fun groupOf(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): ArrivalGroup = when {
        status == CanonicalStatus.OUT_FOR_DELIVERY -> ArrivalGroup.OUT_FOR_DELIVERY
        status == CanonicalStatus.RETURN_IN_PROGRESS -> ArrivalGroup.GOING_BACK
        status in needsAttention -> ArrivalGroup.NEEDS_ATTENTION
        else -> groupByDate(status, etaEpochMillis, nowEpochMillis, zone)
    }

    /** Packages that arrived in the last week, newest first, so a delivery doesn't just vanish. */
    fun justArrived(
        shipments: List<Shipment>,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): List<Shipment> = shipments
        .filter { it.archivedAtEpochMillis == null && (it.manualDelivered || it.status == CanonicalStatus.DELIVERED) }
        .filter { nowEpochMillis - it.arrivedAt() <= JUST_ARRIVED_MS }
        .sortedByDescending { it.arrivedAt() }
        .take(JUST_ARRIVED_MAX)

    private fun Shipment.arrivedAt(): Long = deliveredAtEpochMillis ?: updatedAtEpochMillis

    private const val JUST_ARRIVED_MS = 7 * 24 * 60 * 60 * 1_000L
    private const val JUST_ARRIVED_MAX = 3

    private fun groupByDate(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long,
        zone: ZoneId,
    ): ArrivalGroup {
        val arrival = ArrivalCopy.forShipment(status, etaEpochMillis, nowEpochMillis, zone)
        if (arrival == null || etaEpochMillis == null) return ArrivalGroup.NO_DATE
        if (arrival.isOverdue) return ArrivalGroup.NEEDS_ATTENTION
        val today = dateOf(nowEpochMillis, zone)
        return when (dateOf(etaEpochMillis, zone)) {
            today -> ArrivalGroup.TODAY
            today.plusDays(1) -> ArrivalGroup.TOMORROW
            else -> ArrivalGroup.LATER
        }
    }

    private fun Shipment.isOnTheWay(): Boolean =
        archivedAtEpochMillis == null && !manualDelivered && !status.isTerminal

    private val soonestThenNewest =
        compareBy<Shipment> { it.etaEpochMillis ?: Long.MAX_VALUE }.thenByDescending { it.updatedAtEpochMillis }

    private val needsAttention = setOf(
        CanonicalStatus.FAILED,
        CanonicalStatus.EXCEPTION,
        CanonicalStatus.ATTEMPT_MISSED,
    )
}

/** The date column of a row: "by / 6 PM", "Thu / 28", "Jan / 14". */
data class ArrivalDate(
    val label: String?,
    val value: String,
)

/** What the board says: "Tomorrow" over "By 6 PM". */
data class BoardHeadline(
    val headline: String,
    val detail: String?,
)

object ArrivalBoardCopy {

    private const val DAYS_SHOWN_BY_WEEKDAY = 7L
    private val dayEnd = LocalTime.of(23, 59)

    /**
     * Null when the courier gave no date, or there is nothing to wait for. [underDay] is for lists
     * whose heading already names the day.
     */
    fun date(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        underDay: Boolean = true,
    ): ArrivalDate? {
        val arrival = ArrivalCopy.forShipment(status, etaEpochMillis, nowEpochMillis, zone)
        if (arrival == null || etaEpochMillis == null) return null
        val today = dateOf(nowEpochMillis, zone)
        val day = dateOf(etaEpochMillis, zone)
        val time = timeOf(etaEpochMillis, zone)
        // The section already says "Tomorrow", except when the package is already out for delivery.
        val lastDayShownByTime = if (status == CanonicalStatus.OUT_FOR_DELIVERY) today else today.plusDays(1)
        return when {
            !arrival.isOverdue && time != null && day <= lastDayShownByTime ->
                ArrivalDate(
                    if (underDay) {
                        "by"
                    } else if (day == today) {
                        "Today"
                    } else {
                        "Tomorrow"
                    },
                    time,
                )
            day == today -> ArrivalDate(null, "Today")
            day < today.plusDays(DAYS_SHOWN_BY_WEEKDAY) && day > today.minusDays(DAYS_SHOWN_BY_WEEKDAY) ->
                ArrivalDate(day.format(weekday), day.dayOfMonth.toString())
            else -> ArrivalDate(day.format(month), day.dayOfMonth.toString())
        }
    }

    /** When a finished package arrived: "Dec / 21". */
    fun pastDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): ArrivalDate {
        val day = dateOf(epochMillis, zone)
        return ArrivalDate(day.format(month), day.dayOfMonth.toString())
    }

    /**
     * The date when there is one; otherwise what is happening. Never a guess. A delivered package
     * says the day it came.
     */
    @Suppress("LongParameterList") // The clock and zone are only passed by tests.
    fun headline(
        status: CanonicalStatus,
        etaEpochMillis: Long?,
        place: String?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        deliveredAtEpochMillis: Long? = null,
    ): BoardHeadline {
        val arrival = ArrivalCopy.forShipment(status, etaEpochMillis, nowEpochMillis, zone)
        if (status.isTerminal || arrival == null) {
            val deliveredOn = deliveredAtEpochMillis?.takeIf { status == CanonicalStatus.DELIVERED }
            return BoardHeadline(
                HomeCardCopy.statusLine(status, place),
                deliveredOn?.let { dayOf(it, nowEpochMillis, zone) },
            )
        }
        val group = ArrivalBoard.groupOf(status, etaEpochMillis, nowEpochMillis, zone)
        val time = etaEpochMillis?.let { timeOf(it, zone) }?.let { "By $it" }
        val isToday = etaEpochMillis?.let { dateOf(it, zone) } == dateOf(nowEpochMillis, zone)
        return when {
            group == ArrivalGroup.OUT_FOR_DELIVERY -> outForDelivery(arrival, time.takeIf { isToday }, isToday)
            arrival.isOverdue && status !in saysMoreThanLate ->
                BoardHeadline("Running late", arrival.headline)
            group == ArrivalGroup.NEEDS_ATTENTION ->
                BoardHeadline(HomeCardCopy.statusLine(status, place), arrival.sentence)
            else -> BoardHeadline(arrival.headline.removePrefix("Expected ").replaceFirstChar(Char::uppercase), time)
        }
    }

    private fun outForDelivery(arrival: Arrival, time: String?, isToday: Boolean): BoardHeadline =
        if (isToday &&
            !arrival.isOverdue
        ) {
            BoardHeadline("Today", time)
        } else {
            BoardHeadline("Out for delivery", arrival.sentence)
        }

    private fun dayOf(epochMillis: Long, nowEpochMillis: Long, zone: ZoneId): String {
        val day = dateOf(epochMillis, zone)
        val today = dateOf(nowEpochMillis, zone)
        return when (day) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> day.format(if (day.year == today.year) fullDay else fullDayAndYear)
        }
    }

    private val saysMoreThanLate = setOf(
        CanonicalStatus.FAILED,
        CanonicalStatus.EXCEPTION,
        CanonicalStatus.ATTEMPT_MISSED,
    )

    private val weekday = DateTimeFormatter.ofPattern("EEE")
    private val month = DateTimeFormatter.ofPattern("MMM")
    private val fullDay = DateTimeFormatter.ofPattern("EEEE, d MMMM")
    private val fullDayAndYear = DateTimeFormatter.ofPattern("d MMMM yyyy")
    private val hour = DateTimeFormatter.ofPattern("h a")
    private val hourAndMinute = DateTimeFormatter.ofPattern("h:mm a")

    /** Couriers that only know the day send midnight or 23:59, so those aren't times. */
    private fun timeOf(epochMillis: Long, zone: ZoneId): String? {
        val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
        if (time == LocalTime.MIDNIGHT || time >= dayEnd) return null
        return time.format(if (time.minute == 0) hour else hourAndMinute)
    }
}

/** The four steps every delivery goes through, whatever the courier calls them. */
enum class DeliveryStep(val label: String) {
    PICKED_UP("Picked up"),
    ON_THE_WAY("On the way"),
    OUT_FOR_DELIVERY("Out for delivery"),
    DELIVERED("Delivered"),
    ;

    companion object {
        /** Null when the package isn't moving forward: not picked up yet, going back, lost or cancelled. */
        fun reached(status: CanonicalStatus): DeliveryStep? = when (status) {
            CanonicalStatus.PICKED_UP -> PICKED_UP
            CanonicalStatus.IN_TRANSIT,
            CanonicalStatus.AT_HUB,
            CanonicalStatus.DELAYED,
            CanonicalStatus.REROUTED,
            CanonicalStatus.RESCHEDULED,
            CanonicalStatus.EXCEPTION,
            -> ON_THE_WAY
            CanonicalStatus.OUT_FOR_DELIVERY,
            CanonicalStatus.ATTEMPT_MISSED,
            CanonicalStatus.FAILED,
            -> OUT_FOR_DELIVERY
            CanonicalStatus.DELIVERED -> DELIVERED
            CanonicalStatus.UNKNOWN,
            CanonicalStatus.CREATED,
            CanonicalStatus.RETURN_IN_PROGRESS,
            CanonicalStatus.RETURNED,
            CanonicalStatus.LOST,
            CanonicalStatus.CANCELLED,
            -> null
        }
    }
}

/** False for a package that is going back, lost or cancelled: the way to the door no longer applies. */
val CanonicalStatus.showsRoute: Boolean
    get() = this == CanonicalStatus.UNKNOWN || this == CanonicalStatus.CREATED || DeliveryStep.reached(this) != null

private fun dateOf(epochMillis: Long, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
