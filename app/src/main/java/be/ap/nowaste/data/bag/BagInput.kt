package be.ap.nowaste.data.bag

import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/** What the merchant fills in for a bag (H3). Times are minutes after midnight, today. */
data class BagInput(
    val title: String,
    val description: String,
    val price: Double,
    val originalValue: Double,
    val quantityTotal: Int,
    val pickupStartMinutes: Int,
    val pickupEndMinutes: Int,
    val photoBase64: String,
)

private val priceRegex = Regex("""\d{1,4}(\.\d*)?""")

/** "3,50" and "3.50" both give 3.5. Null for empty, negative, zero, above 9999 or not a number. Rounded to cents. */
fun parsePrice(text: String): Double? {
    val number = text.trim().replace(',', '.')
    if (!priceRegex.matches(number)) return null
    // Round first: 0.001 becomes 0, and a bag for free is not allowed
    return number.toBigDecimal().setScale(2, RoundingMode.HALF_UP).toDouble().takeIf { it > 0 }
}

/** Epoch milliseconds of [minutes] after midnight on [day]. */
fun epochMillisAt(minutes: Int, day: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Long =
    ZonedDateTime.of(day, LocalTime.of(minutes / 60, minutes % 60), zone).toInstant().toEpochMilli()

/** 00:00 of the day of an epoch milliseconds time, in [zone]. */
fun startOfDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

/** Minutes after midnight of an epoch milliseconds time, in [zone]. */
fun minutesOfDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
    return time.hour * 60 + time.minute
}

/** "09:05" */
fun formatMinutes(minutes: Int): String = String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

/**
 * How many of the bags are reserved. Saving a bag always moves it to today, so for a bag of an earlier day this is
 * 0: the merchant offers it again and the old reservations no longer count.
 */
fun reservedToday(total: Int, left: Int, pickupEnd: Long, startOfToday: Long): Int =
    if (pickupEnd < startOfToday) 0 else total - left

/**
 * Bags left after changing the total (H7): bags that are [reserved] already stay reserved.
 * Null when the new total is lower than what customers already reserved.
 */
fun quantityLeftAfterEdit(reserved: Int, newTotal: Int): Int? = if (newTotal < reserved) null else newTotal - reserved

/** Bags left after a cancellation (K11). The merchant may have lowered the total, so never more than [total]. */
fun quantityLeftAfterCancel(total: Int, left: Int, cancelled: Int): Int = minOf(left + cancelled, total)

/** H7: customers with a reservation count on the pickup window, so it stays fixed until it is over. */
fun isPickupWindowLocked(reserved: Int, pickupEnd: Long, now: Long): Boolean = reserved > 0 && pickupEnd > now
