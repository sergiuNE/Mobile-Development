package be.ap.nowaste.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import be.ap.nowaste.data.local.CachedReservation
import be.ap.nowaste.data.reservation.isActive

// setWindow needs at least 10 minutes: from 35 to 25 minutes before the pickup, so about 30
private const val WINDOW_START_BEFORE_PICKUP_MS = 35 * 60_000L
private const val WINDOW_LENGTH_MS = 10 * 60_000L

/** Epoch milliseconds from which the reminder may appear, or null when it is too late (or useless) to plan one. */
fun reminderTime(pickupStart: Long, now: Long): Long? = (pickupStart - WINDOW_START_BEFORE_PICKUP_MS).takeIf { it > now }

/** True between the planned time and the pickup: too late for an alarm, still useful to show right away. */
fun isReminderDue(pickupStart: Long, now: Long): Boolean = pickupStart > now && reminderTime(pickupStart, now) == null

/**
 * Extra: a local notification about 30 minutes before the pickup starts. An inexact alarm is enough for that,
 * and unlike an exact one it needs no special permission.
 */
class PickupReminders(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * Makes the alarms match [orders]. Safe to call again with the same orders: an alarm for the same reservation
     * replaces the old one. A reservation whose window started already keeps its alarm, or had its reminder.
     */
    fun update(orders: List<CachedReservation>, now: Long = System.currentTimeMillis()) {
        orders.filter { it.pickupStart > now }.forEach { order ->
            if (order.isActive(now)) {
                val time = reminderTime(order.pickupStart, now) ?: return@forEach
                alarmManager.setWindow(AlarmManager.RTC_WAKEUP, time, WINDOW_LENGTH_MS, alarmIntent(order.id))
            } else {
                alarmManager.cancel(alarmIntent(order.id))
            }
        }
    }

    /** The data makes the intent unique, so every reservation has its own alarm. */
    private fun alarmIntent(reservationId: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PickupReminderReceiver::class.java).setData("nowaste:reservation/$reservationId".toUri())
            .putExtra(EXTRA_RESERVATION_ID, reservationId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val EXTRA_RESERVATION_ID = "reservationId"
    }
}
