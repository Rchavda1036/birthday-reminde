package com.birthdayheadsup.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.birthdayheadsup.app.BirthdayHeadsUpApp
import com.birthdayheadsup.app.MainActivity
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.notifications.NotificationHelper
import com.birthdayheadsup.app.ui.theme.darkColorsFor
import com.birthdayheadsup.app.ui.theme.lightColorsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val EVENT_ID_KEY = ActionParameters.Key<Long>(NotificationHelper.EXTRA_EVENT_ID)

class UpcomingEventsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val (upcoming, accentColor) = withContext(Dispatchers.IO) {
            val app = context.applicationContext as BirthdayHeadsUpApp
            val events = app.repository.getAllEventsOnce()
                .sortedBy { it.daysUntil(today) }
                .take(5)
            val accent = app.settingsRepository.getSettingsOnce().accentColor
            events to accent
        }

        val providers = ColorProviders(
            light = lightColorsFor(accentColor),
            dark = darkColorsFor(accentColor)
        )

        provideContent {
            GlanceTheme(colors = providers) {
                WidgetContent(upcoming = upcoming, today = today)
            }
        }
    }

    @Composable
    private fun WidgetContent(
        upcoming: List<EventWithReminders>,
        today: LocalDate
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            // Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎂 Birthday Heads-Up",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Upcoming",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            if (upcoming.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap to add your first birthday or anniversary",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                upcoming.forEachIndexed { index, item ->
                    EventWidgetRow(item = item, today = today)
                    if (index < upcoming.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun EventWidgetRow(
        item: EventWithReminders,
        today: LocalDate
    ) {
        val daysLeft = item.daysUntil(today)
        val badgeText = when (daysLeft) {
            0L -> "Today!"
            1L -> "1d"
            else -> "${daysLeft}d"
        }
        val icon = if (item.eventType == EventType.BIRTHDAY) "🎈" else "💐"
        val badgeBg = if (daysLeft == 0L) {
            GlanceTheme.colors.primary
        } else if (item.eventType == EventType.ANNIVERSARY) {
            GlanceTheme.colors.secondaryContainer
        } else {
            GlanceTheme.colors.primaryContainer
        }
        val badgeFg = if (daysLeft == 0L) {
            GlanceTheme.colors.onPrimary
        } else if (item.eventType == EventType.ANNIVERSARY) {
            GlanceTheme.colors.onSecondaryContainer
        } else {
            GlanceTheme.colors.onPrimaryContainer
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .clickable(
                    actionStartActivity<MainActivity>(
                        actionParametersOf(EVENT_ID_KEY to item.event.id)
                    )
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = icon,
                style = TextStyle(fontSize = 13.sp)
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = item.event.name,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                val meta = buildList {
                    add(item.shortDateLabel())
                    item.displayYearsLabel(today)?.let { add(it) }
                }.joinToString(" • ")
                Text(
                    text = meta,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(badgeBg)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(
                        color = badgeFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class UpcomingEventsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpcomingEventsWidget()
}

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        try {
            UpcomingEventsWidget().updateAll(context)
        } catch (_: Exception) {
            // Safe no-op if widget isn't placed or host is temporarily unavailable
        }
    }
}
