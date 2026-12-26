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

object NotificationHelper {
    const val CHANNEL_REMINDERS = "bhu_reminders_channel"
    const val EXTRA_EVENT_ID = "extra_event_id"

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

    fun showEventReminder(
        context: Context,
        item: EventWithReminders,
        reminderTag: String,
        notificationId: Int
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val event = item.event
        val eventType = item.eventType
        val daysLeft = item.daysUntil()
        val years = item.displayYears()
        val emoji = if (eventType == EventType.BIRTHDAY) "🎂" else "💐"

        val title = when (daysLeft) {
            0L -> "$emoji Today is ${event.name}'s ${eventType.label}!"
            1L -> "$emoji Tomorrow is ${event.name}'s ${eventType.label}"
            else -> "$emoji ${event.name}'s ${eventType.label} in $daysLeft days"
        }

        val bodyParts = buildList {
            if (event.relationship.isNotBlank()) add(event.relationship)
            add(item.shortDateLabel())
            if (years != null) {
                add(
                    if (eventType == EventType.BIRTHDAY) "Turning $years"
                    else "${DateCalculator.ordinal(years)} anniversary"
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

        // Tap notification -> open Profile Detail
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_EVENT_ID, event.id)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 1-Tap WhatsApp Wish action
        val whatsAppIntent = WishLauncher.buildWhatsAppIntent(context, wishMessage).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val whatsAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 100_000,
            whatsAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Generic Share action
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
            .setSmallIcon(R.drawable.ic_notification_cake)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\n\nWish: \"$wishMessage\""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                0,
                context.getString(R.string.action_whatsapp_wish),
                whatsAppPendingIntent
            )
            .addAction(
                0,
                context.getString(R.string.action_share_wish),
                sharePendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }
}
