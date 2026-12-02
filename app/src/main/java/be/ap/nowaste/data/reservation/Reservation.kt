package be.ap.nowaste.data.reservation

import be.ap.nowaste.data.local.CachedReservation
import java.security.SecureRandom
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
)

/** Reserved bags per bag id (H5). Cancelled reservations gave their bags back, so they do not count. */
fun reservedQuantityByBag(reservations: List<Reservation>): Map<String, Int> =
    reservations.filter { it.status != ReservationStatus.CANCELLED }
        .groupBy { it.bagId }
        .mapValues { (_, list) -> list.sumOf { it.quantity } }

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
