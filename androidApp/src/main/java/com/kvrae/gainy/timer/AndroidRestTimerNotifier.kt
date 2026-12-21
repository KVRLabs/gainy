package com.kvrae.gainy.timer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kvrae.gainy.MainActivity
import com.kvrae.gainy.R
import com.kvrae.gainy.data.timer.RestTimerNotifier

/**
 * While resting: a silent ongoing countdown notification. When time is up: an alarm
 * fires [RestTimerAlarmReceiver], which posts an alerting "rest over" notification.
 */
class AndroidRestTimerNotifier(private val context: Context) : RestTimerNotifier {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    init {
        createChannels(context)
    }

    override fun schedule(endsAtMillis: Long, exerciseName: String) {
        postCountdown(endsAtMillis, exerciseName)
        val alarmIntent = alarmIntent(exerciseName)
        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, alarmIntent)
        } else {
            // Without the exact-alarm permission the alert may arrive a little late.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, alarmIntent)
        }
    }

    override fun cancel() {
        alarmManager.cancel(alarmIntent(""))
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun postCountdown(endsAtMillis: Long, exerciseName: String) {
        if (!hasNotificationPermission(context)) return
        val remaining = endsAtMillis - System.currentTimeMillis()
        val notification = NotificationCompat.Builder(context, CHANNEL_COUNTDOWN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Resting")
            .setContentText(exerciseName)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endsAtMillis)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(remaining.coerceAtLeast(1))
            .setContentIntent(openAppIntent(context))
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(exerciseName: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, RestTimerAlarmReceiver::class.java).putExtra(EXTRA_EXERCISE, exerciseName),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL_COUNTDOWN = "rest_timer_countdown"
        const val CHANNEL_ALERT = "rest_timer_alert"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_EXERCISE = "exercise"

        fun createChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_COUNTDOWN, "Rest timer countdown", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Shows the running rest timer" }
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERT, "Rest timer finished", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alerts you when your rest is over"
                    enableVibration(true)
                }
            )
        }

        fun hasNotificationPermission(context: Context): Boolean =
            NotificationManagerCompat.from(context).areNotificationsEnabled()

        fun canScheduleExactAlarms(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

        fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
