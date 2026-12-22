package be.ap.nowaste.data.reservation

import be.ap.nowaste.data.local.CachedReservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Random

class ReservationTest {

    private fun reservation(id: String, bagId: String, quantity: Int, code: String, status: ReservationStatus) =
        Reservation(id, bagId, storeId = "store", customerId = "customer", quantity, code, status, createdAt = 0, pickupEnd = 100)

    private val reservations = listOf(
        reservation("r1", "bagA", 2, "AB12CD", ReservationStatus.RESERVED),
        reservation("r2", "bagA", 1, "XY34ZW", ReservationStatus.COLLECTED),
        reservation("r3", "bagA", 3, "QQ11QQ", ReservationStatus.CANCELLED),
        reservation("r4", "bagB", 1, "KL56MN", ReservationStatus.RESERVED),
    )

    @Test
    fun reservedCountSkipsCancelled() {
        assertEquals(3, reservedQuantity(reservations, "bagA", since = 50))
        assertEquals(1, reservedQuantity(reservations, "bagB", since = 50))
    }

    @Test
    fun reservedCountSkipsAnEarlierDay() {
        assertEquals(0, reservedQuantity(reservations, "bagA", since = 200))
    }

    @Test
    fun codeIsFoundCaseAndSpaceInsensitive() {
        assertEquals("r1", findOpenReservation(reservations, "ab12cd")?.id)
        assertEquals("r1", findOpenReservation(reservations, " AB1 2CD ")?.id)
    }

    @Test
    fun usedCancelledOrWrongCodesAreNotFound() {
        assertNull(findOpenReservation(reservations, "XY34ZW"))
        assertNull(findOpenReservation(reservations, "QQ11QQ"))
        assertNull(findOpenReservation(reservations, "ZZZZZZ"))
        assertNull(findOpenReservation(reservations, ""))
    }

    @Test
    fun pickupCodeHasSixReadableCharacters() {
        val random = Random(42)
        repeat(100) {
            val code = newPickupCode(random)
            assertEquals(PICKUP_CODE_LENGTH, code.length)
            // Capitals and digits only, without the look-alikes 0, O, 1 and I
            assertTrue(code, code.all { it in 'A'..'Z' || it in '2'..'9' })
            assertTrue(code, code.none { it in "0O1I" })
        }
    }

    @Test
    fun newPickupCodeIsFoundByTheMerchant() {
        val code = newPickupCode()
        val list = reservations + reservation("r5", "bagC", 1, code, ReservationStatus.RESERVED)
        assertEquals("r5", findOpenReservation(list, code.lowercase())?.id)
    }

    private fun order(id: String, status: String, pickupStart: Long = 1_000, pickupEnd: Long = 2_000) = CachedReservation(
        id, customerId = "customer", bagId = "bag", bagTitle = "Bread", storeName = "Bakery", quantity = 1,
        pickupCode = "AB12CD", pickupStart = pickupStart, pickupEnd = pickupEnd, status = status, createdAt = 0,
    )

    @Test
    fun canCancelOnlyBeforePickupStart() {
        assertTrue(order("a", "reserved").canCancel(now = 999))
        assertFalse(order("a", "reserved").canCancel(now = 1_000))
        assertFalse(order("a", "reserved").canCancel(now = 1_500))
    }

    @Test
    fun collectedCancelledOrUnknownCannotBeCancelled() {
        assertFalse(order("a", "collected").canCancel(now = 0))
        assertFalse(order("a", "cancelled").canCancel(now = 0))
        assertFalse(order("a", "lost").canCancel(now = 0))
    }

    @Test
    fun activeMeansReservedAndPickupNotOver() {
        assertTrue(order("a", "reserved").isActive(now = 1_500))
        assertFalse(order("a", "reserved").isActive(now = 2_000))
        assertFalse(order("a", "collected").isActive(now = 0))
        assertFalse(order("a", "cancelled").isActive(now = 0))
    }

    @Test
    fun ordersAreSplitInActiveAndPastKeepingTheOrder() {
        val orders = listOf(
            order("r1", "reserved"),
            order("r2", "cancelled"),
            order("r3", "reserved", pickupEnd = 500),
            order("r4", "reserved"),
            order("r5", "collected"),
        )
        val (active, past) = splitActiveAndPast(orders, now = 600)
        assertEquals(listOf("r1", "r4"), active.map { it.id })
        assertEquals(listOf("r2", "r3", "r5"), past.map { it.id })
        assertEquals(Pair(emptyList<CachedReservation>(), emptyList<CachedReservation>()), splitActiveAndPast(emptyList(), now = 0))
    }

    private fun paidOrder(status: String, quantity: Int, price: Double, originalValue: Double) =
        order("a", status).copy(quantity = quantity, price = price, originalValue = originalValue)

    @Test
    fun moneySavedCountsOnlyCollectedOrders() {
        val orders = listOf(
            paidOrder("collected", 1, price = 4.0, originalValue = 12.0),
            paidOrder("reserved", 1, price = 4.0, originalValue = 12.0),
            paidOrder("cancelled", 1, price = 4.0, originalValue = 12.0),
        )
        assertEquals(8.0, moneySaved(orders), 0.001)
    }

    @Test
    fun moneySavedMultipliesByQuantity() {
        val orders = listOf(
            paidOrder("collected", 3, price = 4.0, originalValue = 12.0),
            paidOrder("collected", 2, price = 5.0, originalValue = 10.0),
        )
        assertEquals(34.0, moneySaved(orders), 0.001)
    }

    @Test
    fun moneySavedOfNoOrdersIsZero() {
        assertEquals(0.0, moneySaved(emptyList()), 0.001)
    }

    @Test
    fun moneySavedIgnoresMissingValuesAndNeverGoesNegative() {
        val orders = listOf(
            paidOrder("collected", 2, price = 0.0, originalValue = 0.0),
            paidOrder("collected", 1, price = 9.0, originalValue = 0.0),
            paidOrder("collected", 1, price = 5.0, originalValue = 8.0),
        )
        assertEquals(3.0, moneySaved(orders), 0.001)
    }

    private fun sale(status: ReservationStatus, quantity: Int, price: Double, createdAt: Long) =
        Reservation("r", "bag", "store", "customer", quantity, "AB12CD", status, createdAt, price)

    @Test
    fun salesStatsCountSoldCollectedAndRevenueSince() {
        val list = listOf(
            sale(ReservationStatus.RESERVED, 2, price = 4.0, createdAt = 1_000),
            sale(ReservationStatus.COLLECTED, 3, price = 5.0, createdAt = 1_000),
            sale(ReservationStatus.CANCELLED, 4, price = 5.0, createdAt = 1_000),
            // Last week: not counted
            sale(ReservationStatus.COLLECTED, 1, price = 9.0, createdAt = 999),
        )
        assertEquals(SalesStats(sold = 5, collected = 3, revenue = 15.0), salesStats(list, since = 1_000))
        assertEquals(SalesStats(0, 0, 0.0), salesStats(emptyList(), since = 0))
    }

    @Test
    fun weekStartsOnMondayAtMidnight() {
        val zone = ZoneId.of("Europe/Brussels")
        val monday = LocalDateTime.of(2026, 11, 30, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val wednesday = LocalDateTime.of(2026, 12, 2, 15, 30).atZone(zone).toInstant().toEpochMilli()
        val sunday = LocalDateTime.of(2026, 12, 6, 23, 59).atZone(zone).toInstant().toEpochMilli()
        assertEquals(monday, startOfWeek(wednesday, zone))
        assertEquals(monday, startOfWeek(sunday, zone))
        assertEquals(monday, startOfWeek(monday, zone))
    }

    @Test
    fun statusMapsToFirestoreValue() {
        ReservationStatus.entries.forEach { assertEquals(it, ReservationStatus.fromValue(it.value)) }
        assertNull(ReservationStatus.fromValue("lost"))
    }
}
