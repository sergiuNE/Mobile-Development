package be.ap.nowaste.data.reservation

import be.ap.nowaste.data.local.CachedReservation
import java.security.SecureRandom
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Random

const val PICKUP_CODE_LENGTH = 6

// No 0/O and 1/I: the merchant reads the code from the customer's screen and types it (H6)
private const val PICKUP_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

/** K9: a random code of 6 characters, shown to the customer and checked by the merchant. */
fun newPickupCode(random: Random = SecureRandom()): String =
    (1..PICKUP_CODE_LENGTH).map { PICKUP_CODE_ALPHABET[random.nextInt(PICKUP_CODE_ALPHABET.length)] }.joinToString("")

// The value is what we store in the "status" field of reservations/{id}.
enum class ReservationStatus(val value: String) {
    RESERVED("reserved"),
    COLLECTED("collected"),
    CANCELLED("cancelled");

    companion object {
        fun fromValue(value: String?): ReservationStatus? = entries.find { it.value == value }
    }
}

/** A reservation, as stored in reservations/{id}. [createdAt] is epoch milliseconds. */
data class Reservation(
    val id: String,
    val bagId: String,
    val storeId: String,
    val customerId: String,
    val quantity: Int,
    val pickupCode: String,
    val status: ReservationStatus,
    val createdAt: Long,
    /** Price per bag, copied from the bag when reserving. Older reservations without it count as 0. */
    val price: Double = 0.0,
    val pickupEnd: Long = 0,
)

/** Merchant stats: bags sold (not cancelled), bags collected and the revenue of the collected bags. */
data class SalesStats(val sold: Int, val collected: Int, val revenue: Double)

/** Stats over the reservations created since [since] (epoch milliseconds). */
fun salesStats(reservations: List<Reservation>, since: Long): SalesStats {
    val sold = reservations.filter { it.createdAt >= since && it.status != ReservationStatus.CANCELLED }
    val collected = sold.filter { it.status == ReservationStatus.COLLECTED }
    return SalesStats(sold.sumOf { it.quantity }, collected.sumOf { it.quantity }, collected.sumOf { it.price * it.quantity })
}

/** Monday 00:00 of the week of [now], in [zone]. */
fun startOfWeek(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .atStartOfDay(zone).toInstant().toEpochMilli()

/**
 * How many of one bag are reserved (H5). Cancelled reservations gave their bags back, so they do not count.
 * [since] is the start of the day the bag is offered: the merchant may offer the same bag again on another day.
 */
fun reservedQuantity(reservations: List<Reservation>, bagId: String, since: Long): Int =
    reservations.filter { it.bagId == bagId && it.status != ReservationStatus.CANCELLED && it.pickupEnd >= since }
        .sumOf { it.quantity }

/** K11: a customer may cancel until the pickup window starts, and only a reservation that is still open. */
fun canCancel(status: ReservationStatus?, pickupStart: Long, now: Long): Boolean =
    status == ReservationStatus.RESERVED && now < pickupStart

fun CachedReservation.canCancel(now: Long): Boolean = canCancel(ReservationStatus.fromValue(status), pickupStart, now)

/** K10: active means still to be picked up: reserved and the pickup window is not over. */
fun CachedReservation.isActive(now: Long): Boolean =
    ReservationStatus.fromValue(status) == ReservationStatus.RESERVED && pickupEnd > now

/** K10: the active orders first, then the past ones (collected, cancelled or expired). The order inside each list stays. */
fun splitActiveAndPast(orders: List<CachedReservation>, now: Long): Pair<List<CachedReservation>, List<CachedReservation>> =
    orders.partition { it.isActive(now) }

/** Money saved: (originalValue - price) * quantity over the collected orders. Never negative per order, so missing values (0.0) add nothing. */
fun moneySaved(orders: List<CachedReservation>): Double =
    orders.filter { ReservationStatus.fromValue(it.status) == ReservationStatus.COLLECTED }
        .sumOf { maxOf(it.originalValue - it.price, 0.0) * it.quantity }

/** Pickup codes are shown in capitals, but the merchant may type them in lowercase or with spaces. */
fun normalizePickupCode(code: String): String = code.filterNot { it.isWhitespace() }.uppercase()

/** The open reservation with this pickup code (H6), or null when the code is wrong or already used. */
fun findOpenReservation(reservations: List<Reservation>, code: String): Reservation? {
    val normalized = normalizePickupCode(code)
    if (normalized.isEmpty()) return null
    return reservations.find { it.status == ReservationStatus.RESERVED && it.pickupCode.uppercase() == normalized }
}
