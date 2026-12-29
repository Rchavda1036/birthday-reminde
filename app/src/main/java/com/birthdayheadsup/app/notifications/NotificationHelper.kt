package com.birthdayheadsup.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.birthdayheadsup.app.MainActivity
import com.birthdayheadsup.app.R
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.domain.DateCalculator
import com.birthdayheadsup.app.domain.WishLauncher
import com.birthdayheadsup.app.domain.WishTemplates
import java.time.LocalDate

object NotificationHelper {
    const val CHANNEL_REMINDERS = "bhu_reminders_channel"
    const val EXTRA_EVENT_ID = "extra_event_id"

    private const val DELIVERY_PREFS = "bhu_delivery_dedup"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
                setShowBadge(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Prevents duplicate notifications on the same calendar day when both AlarmManager
     * and the WorkManager safety-net worker are active.
     */
    fun showEventReminderIfNotDeliveredToday(
        context: Context,
        item: EventWithReminders,
        reminderKey: String,
        reminderTag: String,
        notificationId: Int
    ) {
        val today = LocalDate.now()
        val dedupKey = "${item.event.id}_${reminderKey}_$today"
        val prefs = context.getSharedPreferences(DELIVERY_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(dedupKey, false)) return

        val posted = showEventReminder(context, item, reminderTag, notificationId)
        if (posted) {
            // Keep prefs small by pruning stale keys older than ~20 entries
            val editor = prefs.edit()
            val all = prefs.all.keys
            if (all.size > 150) {
                all.filter { !it.endsWith(today.toString()) }.forEach { editor.remove(it) }
            }
            editor.putBoolean(dedupKey, true).apply()
        }
    }

    fun showEventReminder(
        context: Context,
        item: EventWithReminders,
        reminderTag: String,
        notificationId: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannels(context)

        val event = item.event
        val eventType = item.eventType
        val daysLeft = item.daysUntil()
        val years = item.displayYears()
        val prefix = if (eventType == EventType.BIRTHDAY) "✦" else "♥"

        val title = when (daysLeft) {
            0L -> "$prefix Today is ${event.name}'s ${eventType.label}!"
            1L -> "$prefix Tomorrow is ${event.name}'s ${eventType.label}"
            else -> "$prefix ${event.name}'s ${eventType.label} in $daysLeft days"
        }

        val bodyParts = buildList {
            if (event.relationship.isNotBlank()) add(event.relationship)
            add(item.shortDateLabel())
            if (years != null) {
                add(
                    if (eventType == EventType.BIRTHDAY) "Turning $years"
                    else "$years ${if (years == 1) "year" else "years"} (${DateCalculator.ordinal(years)})"
                )
            }
            if (reminderTag.isNotBlank() && daysLeft > 0L) add("($reminderTag)")
        }
        val body = bodyParts.joinToString(" • ")

        val wishMessage = WishTemplates.defaultWish(
            name = event.name,
            eventType = eventType,
            customMessage = event.customMessage,
            years = years
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_EVENT_ID, event.id)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val whatsAppIntent = WishLauncher.buildWhatsAppIntent(context, wishMessage).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val whatsAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 100_000,
            whatsAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shareIntent = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, wishMessage)
            },
            "Send wish to ${event.name}"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val sharePendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 200_000,
            shareIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_milestone)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\n\nWish: \"$wishMessage\""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, context.getString(R.string.action_whatsapp_wish), whatsAppPendingIntent)
            .addAction(0, context.getString(R.string.action_share_wish), sharePendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
