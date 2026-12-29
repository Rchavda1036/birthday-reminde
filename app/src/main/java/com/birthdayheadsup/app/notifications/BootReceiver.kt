package com.birthdayheadsup.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.birthdayheadsup.app.BirthdayHeadsUpApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores all scheduled alarms, WorkManager periodic fallback, and home screen widget after
 * reboot, app update, clock/timezone changes, or exact-alarm permission grant.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
        if (action !in supported) return

        val pendingResult = goAsync()
        val app = context.applicationContext as BirthdayHeadsUpApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper.createNotificationChannels(context)
                ReminderFallbackWorker.enqueuePeriodic(context)
                app.repository.rescheduleAllAlarmsAndRefreshWidget()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
