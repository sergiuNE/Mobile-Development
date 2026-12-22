package be.ap.nowaste.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import be.ap.nowaste.MainActivity
import be.ap.nowaste.R
import be.ap.nowaste.data.local.AppDatabase
import be.ap.nowaste.data.local.CachedReservation
import be.ap.nowaste.data.reservation.ReservationRepository
import be.ap.nowaste.data.reservation.isActive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "pickup_reminders"

/** Shows the reminder when its alarm goes off, and plans all alarms again after a restart: Android forgets them then. */
class PickupReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Reading Room takes a moment: goAsync keeps the app alive until finish()
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Only the orders of whoever is logged in now
                val orders = ReservationRepository().customerOrders(AppDatabase.get(context).cachedReservationDao()).first()
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    PickupReminders(context).update(orders)
                    // The phone was off when these had to appear
                    val now = System.currentTimeMillis()
                    orders.filter { it.isActive(now) && isReminderDue(it.pickupStart, now) }.forEach { showReminder(context, it) }
                } else {
                    val id = intent.getStringExtra(PickupReminders.EXTRA_RESERVATION_ID)
                    // It may be collected or cancelled in the meantime
                    orders.find { it.id == id && it.isActive(System.currentTimeMillis()) }?.let { showReminder(context, it) }
                }
            } finally {
                result.finish()
            }
        }
    }

    private fun showReminder(context: Context, order: CachedReservation) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val time = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        val openOrders = PendingIntent.getActivity(
            context,
            0,
            // CLEAR_TOP: an open app starts again on Orders
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_ORDERS, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = context.getString(
            R.string.reminder_text,
            order.bagTitle,
            order.storeName,
            time.format(Instant.ofEpochMilli(order.pickupStart)),
            time.format(Instant.ofEpochMilli(order.pickupEnd)),
        )
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        manager.notify(
            order.id,
            0,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openOrders)
                .setAutoCancel(true)
                .build(),
        )
    }
}
