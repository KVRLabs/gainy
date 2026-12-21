package com.kvrae.gainy.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kvrae.gainy.R
import com.kvrae.gainy.timer.AndroidRestTimerNotifier.Companion.CHANNEL_ALERT
import com.kvrae.gainy.timer.AndroidRestTimerNotifier.Companion.EXTRA_EXERCISE
import com.kvrae.gainy.timer.AndroidRestTimerNotifier.Companion.NOTIFICATION_ID

/** Fires when the rest period ends and replaces the countdown with an alerting notification. */
class RestTimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!AndroidRestTimerNotifier.hasNotificationPermission(context)) return
        AndroidRestTimerNotifier.createChannels(context)
        val exercise = intent.getStringExtra(EXTRA_EXERCISE).orEmpty()
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Rest is over")
            .setContentText(if (exercise.isBlank()) "Time for your next set" else "Next set: $exercise")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(AndroidRestTimerNotifier.openAppIntent(context))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
        }
    }
}
