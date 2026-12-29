package com.birthdayheadsup.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.birthdayheadsup.app.BirthdayHeadsUpApp
import com.birthdayheadsup.app.data.model.ReminderOffsetType
import com.birthdayheadsup.app.data.model.ReminderPresets
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager safety net backing up AlarmManager.
 * - Periodic check (every 6 hours) keeps alarms alive after OEM battery kills and delivers
 *   missed same-day reminders (deduplicated per event+key+year in NotificationHelper).
 * - One-time backup job is queued whenever exact alarm permission isn't granted.
 */
class ReminderFallbackWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as BirthdayHeadsUpApp
        val eventId = inputData.getLong(AlarmScheduler.EXTRA_EVENT_ID, -1L)

        return try {
            NotificationHelper.createNotificationChannels(applicationContext)

            if (eventId > 0L) {
                // One-time fallback reminder
                val item = app.repository.getEventOnce(eventId)
                if (item != null) {
                    val key = inputData.getString(AlarmScheduler.EXTRA_REMINDER_KEY).orEmpty()
                    val tag = inputData.getString(AlarmScheduler.EXTRA_REMINDER_TAG).orEmpty()
                    val notifId = inputData.getInt(AlarmScheduler.EXTRA_NOTIFICATION_ID, eventId.toInt())
                    NotificationHelper.showEventReminderIfNotDeliveredToday(
                        context = applicationContext,
                        item = item,
                        reminderKey = key,
                        reminderTag = tag,
                        notificationId = notifId
                    )
                    AlarmScheduler.scheduleEvent(applicationContext, item)
                }
            } else {
                // Periodic health check: reschedule alarms & catch any missed alerts due now
                val events = app.repository.getAllEventsOnce()
                val today = LocalDate.now()
                val now = LocalTime.now()

                events.forEach { item ->
                    val daysLeft = item.daysUntil(today)
                    val baseTime = LocalTime.of(
                        item.effectiveReminderHour().coerceIn(0, 23),
                        item.effectiveReminderMinute().coerceIn(0, 59)
                    )

                    if (item.event.default7DayReminderEnabled && daysLeft == 7L && !now.isBefore(baseTime)) {
                        NotificationHelper.showEventReminderIfNotDeliveredToday(
                            context = applicationContext,
                            item = item,
                            reminderKey = AlarmScheduler.KEY_DEFAULT_7D,
                            reminderTag = "7 days before",
                            notificationId = AlarmScheduler.requestCodeFor(item.event.id, AlarmScheduler.KEY_DEFAULT_7D)
                        )
                    }
                    if (item.event.onDayReminderEnabled && daysLeft == 0L && !now.isBefore(baseTime)) {
                        NotificationHelper.showEventReminderIfNotDeliveredToday(
                            context = applicationContext,
                            item = item,
                            reminderKey = AlarmScheduler.KEY_ON_DAY,
                            reminderTag = "Reminder",
                            notificationId = AlarmScheduler.requestCodeFor(item.event.id, AlarmScheduler.KEY_ON_DAY)
                        )
                    }
                    item.reminders.filter { it.enabled }.forEach { reminder ->
                        val offsetType = runCatching { ReminderOffsetType.valueOf(reminder.offsetType) }
                            .getOrDefault(ReminderOffsetType.DAYS_BEFORE)
                        val rTime = LocalTime.of(
                            (reminder.customHour ?: item.effectiveReminderHour()).coerceIn(0, 23),
                            (reminder.customMinute ?: item.effectiveReminderMinute()).coerceIn(0, 59)
                        )
                        val isDueToday = when (offsetType) {
                            ReminderOffsetType.ON_DAY -> daysLeft == 0L && !now.isBefore(rTime)
                            ReminderOffsetType.DAYS_BEFORE -> daysLeft == reminder.offsetAmount.toLong() && !now.isBefore(rTime)
                            ReminderOffsetType.HOURS_BEFORE -> daysLeft == 0L
                        }
                        if (isDueToday) {
                            val key = "custom_${reminder.id}"
                            val tag = ReminderPresets.formatLabel(
                                offsetType,
                                reminder.offsetAmount,
                                reminder.customHour,
                                reminder.customMinute
                            )
                            NotificationHelper.showEventReminderIfNotDeliveredToday(
                                context = applicationContext,
                                item = item,
                                reminderKey = key,
                                reminderTag = tag,
                                notificationId = AlarmScheduler.requestCodeFor(item.event.id, key)
                            )
                        }
                    }
                }
                AlarmScheduler.rescheduleAll(applicationContext, events)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "bhu_reminder_periodic_check"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderFallbackWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueOneTime(
            context: Context,
            eventId: Long,
            reminderKey: String,
            reminderTag: String,
            notificationId: Int,
            delayMillis: Long
        ) {
            val safeDelay = delayMillis.coerceAtLeast(1_000L)
            // Avoid enqueueing multi-month delays far beyond practical WorkManager window
            if (safeDelay > TimeUnit.DAYS.toMillis(30)) return

            val request = OneTimeWorkRequestBuilder<ReminderFallbackWorker>()
                .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        AlarmScheduler.EXTRA_EVENT_ID to eventId,
                        AlarmScheduler.EXTRA_REMINDER_KEY to reminderKey,
                        AlarmScheduler.EXTRA_REMINDER_TAG to reminderTag,
                        AlarmScheduler.EXTRA_NOTIFICATION_ID to notificationId
                    )
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "bhu_fallback_${eventId}_$reminderKey",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancelOneTime(context: Context, eventId: Long, reminderKey: String) {
            WorkManager.getInstance(context).cancelUniqueWork("bhu_fallback_${eventId}_$reminderKey")
        }
    }
}
