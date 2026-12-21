package com.kvrae.gainy.timer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kvrae.gainy.presentation.settings.SettingTitle

/** Android-only settings: notification permission and exact alarms for the rest timer. */
@Composable
fun RestTimerPermissionSettings() {
    val context = LocalContext.current
    var notificationsOn by remember { mutableStateOf(AndroidRestTimerNotifier.hasNotificationPermission(context)) }
    var exactAlarmsOn by remember { mutableStateOf(AndroidRestTimerNotifier.canScheduleExactAlarms(context)) }

    // Re-check when returning from the system settings screens.
    LifecycleResumeEffect(Unit) {
        notificationsOn = AndroidRestTimerNotifier.hasNotificationPermission(context)
        exactAlarmsOn = AndroidRestTimerNotifier.canScheduleExactAlarms(context)
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsOn = AndroidRestTimerNotifier.hasNotificationPermission(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        SettingTitle(
            "Rest timer alerts",
            "Get notified when rest is over while Gainy is in the background.",
        )
        if (notificationsOn) {
            Text("Notifications: on", style = MaterialTheme.typography.bodyMedium)
        } else {
            OutlinedButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }) { Text("Allow notifications") }
        }
        if (exactAlarmsOn) {
            Text("On-time alerts: on", style = MaterialTheme.typography.bodyMedium)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Text(
                "Without exact alarms Android may deliver the alert a little late.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                )
            }) { Text("Allow on-time alerts") }
        }
    }
}
