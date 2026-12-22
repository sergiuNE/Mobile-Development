package be.ap.nowaste.ui.bagdetail

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import be.ap.nowaste.R

/**
 * Extra: tells that a reminder will come, or explains it and asks for POST_NOTIFICATIONS after a tap.
 * The alarm is planned either way, so allowing notifications later also works.
 */
@SuppressLint("InlinedApi") // Only the name of the permission: older versions do not know it and answer at once
@Composable
internal fun ReminderCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val notifications = remember(context) { NotificationManagerCompat.from(context) }
    var isAllowed by remember { mutableStateOf(notifications.areNotificationsEnabled()) }
    var isPermanentlyDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        isAllowed = notifications.areNotificationsEnabled()
        // Same rule as for the location: no rationale after a refusal means Android will not ask again.
        // Granted but not allowed: turned off in the settings, so only the settings help
        isPermanentlyDenied = !isAllowed && (granted || activity == null ||
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS))
    }
    // Back from the settings
    LifecycleResumeEffect(Unit) {
        isAllowed = notifications.areNotificationsEnabled()
        onPauseOrDispose { }
    }

    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(
                    when {
                        isAllowed -> R.string.reminder_planned
                        isPermanentlyDenied -> R.string.reminder_blocked
                        else -> R.string.reminder_offer
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (!isAllowed) {
                TextButton(
                    onClick = {
                        if (isPermanentlyDenied) {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        } else {
                            // Before Android 13 this gives an answer at once, without a dialog
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                ) {
                    Text(stringResource(if (isPermanentlyDenied) R.string.location_open_settings else R.string.reminder_allow))
                }
            }
        }
    }
}
