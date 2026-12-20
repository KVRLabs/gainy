package com.kvrae.gainy.timer

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.data.timer.RestTimerNotifier
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/** Schedules a local notification for the end of the rest period. */
class IosRestTimerNotifier : RestTimerNotifier {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private var authorizationRequested = false

    override fun schedule(endsAtMillis: Long, exerciseName: String) {
        requestAuthorizationOnce()
        cancel()
        val seconds = (endsAtMillis - currentTimeMillis()) / 1000.0
        if (seconds <= 0) return
        val content = UNMutableNotificationContent().apply {
            setTitle("Rest is over")
            setBody(if (exerciseName.isBlank()) "Time for your next set" else "Next set: $exerciseName")
            setSound(UNNotificationSound.defaultSound())
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(REQUEST_ID, content, trigger),
            withCompletionHandler = null,
        )
    }

    override fun cancel() {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(REQUEST_ID))
        center.removeDeliveredNotificationsWithIdentifiers(listOf(REQUEST_ID))
    }

    private fun requestAuthorizationOnce() {
        if (authorizationRequested) return
        authorizationRequested = true
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> }
    }

    private companion object {
        const val REQUEST_ID = "gainy.rest-timer"
    }
}
