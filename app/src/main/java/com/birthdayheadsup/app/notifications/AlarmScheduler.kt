package com.birthdayheadsup.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.birthdayheadsup.app.data.local.ReminderEntity
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.data.model.ReminderOffsetType
import com.birthdayheadsup.app.data.model.ReminderPresets
import com.birthdayheadsup.app.domain.DateCalculator

object AlarmScheduler {
    const val EXTRA_EVENT_ID = "alarm_event_id"
    const val EXTRA_REMINDER_KEY = "alarm_reminder_key"
    const val EXTRA_REMINDER_TAG = "alarm_reminder_tag"
    const val EXTRA_NOTIFICATION_ID = "alarm_notification_id"

    private const val KEY_DEFAULT_7D = "default_7d"
    private const val KEY_ON_DAY = "on_day"

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleEvent(context: Context, item: EventWithReminders) {
        // Always cancel old alarms for this event first so edits never leave stale alarms
        cancelEvent(context, item.event.id, item.reminders)

        val event = item.event
        val baseHour = item.effectiveReminderHour()
        val baseMinute = item.effectiveReminderMinute()

        // 1. Default automatic reminder 7 days before
        if (event.default7DayReminderEnabled) {
            val triggerAt = DateCalculator.nextTriggerMillis(
                month = event.month,
                day = event.day,
                baseHour = baseHour,
                baseMinute = baseMinute,
                daysBefore = 7
            )
            scheduleSingle(
                context = context,
                eventId = event.id,
                reminderKey = KEY_DEFAULT_7D,
                reminderTag = "7 days before",
                triggerAtMillis = triggerAt
            )
        }

        // 2. Default on-the-day reminder at person's reminder time (9:00 AM default)
        if (event.onDayReminderEnabled) {
            val triggerAt = DateCalculator.nextTriggerMillis(
                month = event.month,
                day = event.day,
                baseHour = baseHour,
                baseMinute = baseMinute,
                daysBefore = 0
            )
            scheduleSingle(
                context = context,
                eventId = event.id,
                reminderKey = KEY_ON_DAY,
                reminderTag = "Reminder",
                triggerAtMillis = triggerAt
            )
        }

        // 3. Multiple custom reminders per person
        item.reminders.filter { it.enabled }.forEach { reminder ->
            val offsetType = runCatching { ReminderOffsetType.valueOf(reminder.offsetType) }
                .getOrDefault(ReminderOffsetType.DAYS_BEFORE)
            val daysBefore = if (offsetType == ReminderOffsetType.DAYS_BEFORE) reminder.offsetAmount else 0
            val hoursBefore = if (offsetType == ReminderOffsetType.HOURS_BEFORE) reminder.offsetAmount else 0

            val triggerAt = DateCalculator.nextTriggerMillis(
                month = event.month,
                day = event.day,
                baseHour = baseHour,
                baseMinute = baseMinute,
                daysBefore = daysBefore,
                hoursBefore = hoursBefore,
                overrideHour = reminder.customHour,
                overrideMinute = reminder.customMinute
            )
            val tag = ReminderPresets.formatLabel(
                type = offsetType,
                amount = reminder.offsetAmount,
                customHour = reminder.customHour,
                customMinute = reminder.customMinute
            )
            scheduleSingle(
                context = context,
                eventId = event.id,
                reminderKey = "custom_${reminder.id}",
                reminderTag = tag,
                triggerAtMillis = triggerAt
            )
        }
    }

    fun cancelEvent(context: Context, eventId: Long, reminders: List<ReminderEntity> = emptyList()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelKey(context, alarmManager, eventId, KEY_DEFAULT_7D)
        cancelKey(context, alarmManager, eventId, KEY_ON_DAY)
        reminders.forEach { cancelKey(context, alarmManager, eventId, "custom_${it.id}") }
    }

    fun rescheduleAll(context: Context, events: List<EventWithReminders>) {
        events.forEach { scheduleEvent(context, it) }
    }

    private fun scheduleSingle(
        context: Context,
        eventId: Long,
        reminderKey: String,
        reminderTag: String,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = requestCodeFor(eventId, reminderKey)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.birthdayheadsup.app.ACTION_FIRE_REMINDER"
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_REMINDER_KEY, reminderKey)
            putExtra(EXTRA_REMINDER_TAG, reminderTag)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val useExact = canScheduleExactAlarms(context)
        try {
            if (useExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Graceful fallback when exact alarm privilege is revoked at runtime
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelKey(
        context: Context,
        alarmManager: AlarmManager,
        eventId: Long,
        reminderKey: String
    ) {
        val requestCode = requestCodeFor(eventId, reminderKey)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.birthdayheadsup.app.ACTION_FIRE_REMINDER"
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun requestCodeFor(eventId: Long, reminderKey: String): Int {
        return ("${eventId}_$reminderKey".hashCode() and 0x7FFFFFFF).coerceAtLeast(1)
    }
}
