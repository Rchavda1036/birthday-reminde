package com.birthdayheadsup.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.birthdayheadsup.app.BirthdayHeadsUpApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives AlarmManager trigger, shows rich reminder notification with WhatsApp wish action,
 * and automatically reschedules this event's alarms for next year.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(AlarmScheduler.EXTRA_EVENT_ID, -1L)
        if (eventId <= 0L) return

        val reminderTag = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_TAG).orEmpty()
        val notificationId = intent.getIntExtra(
            AlarmScheduler.EXTRA_NOTIFICATION_ID,
            eventId.toInt()
        )

        val pendingResult = goAsync()
        val app = context.applicationContext as BirthdayHeadsUpApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val item = app.repository.getEventOnce(eventId)
                if (item != null) {
                    NotificationHelper.showEventReminder(context, item, reminderTag, notificationId)
                    // Reschedule so recurring annual alerts continue indefinitely offline
                    AlarmScheduler.scheduleEvent(context, item)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
