package be.ap.nowaste.data.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickupRemindersTest {

    private val minute = 60_000L
    private val pickupStart = 1_000 * minute

    @Test
    fun reminderComesAboutHalfAnHourBeforeThePickup() {
        assertEquals(pickupStart - 35 * minute, reminderTime(pickupStart, now = pickupStart - 120 * minute))
    }

    @Test
    fun noReminderWhenThePickupStartsTooSoonOrAlreadyStarted() {
        // Also at the moment the alarm goes off: planning it again would show the reminder twice
        assertNull(reminderTime(pickupStart, now = pickupStart - 35 * minute))
        assertNull(reminderTime(pickupStart, now = pickupStart - 10 * minute))
        assertNull(reminderTime(pickupStart, now = pickupStart + minute))
    }
}
