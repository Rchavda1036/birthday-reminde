package com.birthdayheadsup.app.data.repository

import android.content.Context
import com.birthdayheadsup.app.data.local.CustomRelationshipEntity
import com.birthdayheadsup.app.data.local.EventDao
import com.birthdayheadsup.app.data.local.EventEntity
import com.birthdayheadsup.app.data.local.PhotoStorage
import com.birthdayheadsup.app.data.local.ReminderEntity
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.data.model.RelationshipCatalog
import com.birthdayheadsup.app.notifications.AlarmScheduler
import com.birthdayheadsup.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EventRepository(
    private val context: Context,
    private val dao: EventDao
) {
    val allEvents: Flow<List<EventWithReminders>> = dao.observeAllWithReminders().map { list ->
        list.map { EventWithReminders(it.event, it.reminders) }
    }

    val customRelationships: Flow<List<CustomRelationshipEntity>> = dao.observeCustomRelationships()

    fun observeEvent(id: Long): Flow<EventWithReminders?> = dao.observeEventWithReminders(id).map { rel ->
        rel?.let { EventWithReminders(it.event, it.reminders) }
    }

    suspend fun getAllEventsOnce(): List<EventWithReminders> {
        return dao.getAllWithRemindersOnce().map { EventWithReminders(it.event, it.reminders) }
    }

    suspend fun getEventOnce(id: Long): EventWithReminders? {
        return dao.getEventWithRemindersOnce(id)?.let { EventWithReminders(it.event, it.reminders) }
    }

    suspend fun getCustomRelationshipsOnce(): List<CustomRelationshipEntity> {
        return dao.getCustomRelationshipsOnce()
    }

    suspend fun saveCustomRelationshipIfNeeded(label: String) {
        val trimmed = label.trim()
        if (RelationshipCatalog.isCustom(trimmed)) {
            dao.insertCustomRelationship(CustomRelationshipEntity(label = trimmed))
        }
    }

    suspend fun deleteCustomRelationship(id: Long) {
        dao.deleteCustomRelationshipById(id)
    }

    suspend fun upsertEvent(
        event: EventEntity,
        reminders: List<ReminderEntity>,
        previousPhotoPath: String? = null
    ): Long {
        saveCustomRelationshipIfNeeded(event.relationship)
        val savedId = dao.upsertEventWithReminders(
            event.copy(updatedAt = System.currentTimeMillis()),
            reminders
        )
        if (!previousPhotoPath.isNullOrBlank() && previousPhotoPath != event.photoPath) {
            PhotoStorage.deletePhoto(previousPhotoPath)
        }
        val persisted = getEventOnce(savedId)
        if (persisted != null) {
            AlarmScheduler.scheduleEvent(context, persisted)
        }
        WidgetUpdater.refreshAll(context)
        return savedId
    }

    suspend fun toggleFavourite(eventId: Long, newValue: Boolean) {
        dao.setFavourite(eventId, newValue)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun deleteEvent(event: EventEntity) {
        AlarmScheduler.cancelEvent(context, event.id, dao.getRemindersForEvent(event.id))
        PhotoStorage.deletePhoto(event.photoPath)
        dao.deleteEvent(event)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun rescheduleAllAlarmsAndRefreshWidget() {
        val events = getAllEventsOnce()
        AlarmScheduler.rescheduleAll(context, events)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun replaceAllData(
        events: List<Pair<EventEntity, List<ReminderEntity>>>,
        customRelationships: List<String>
    ) {
        // Cancel existing alarms before clearing
        getAllEventsOnce().forEach { AlarmScheduler.cancelEvent(context, it.event.id, it.reminders) }
        dao.clearAllEvents()
        dao.clearCustomRelationships()

        customRelationships.distinctBy { it.lowercase() }.forEach { label ->
            val trimmed = label.trim()
            if (RelationshipCatalog.isCustom(trimmed)) {
                dao.insertCustomRelationship(CustomRelationshipEntity(label = trimmed))
            }
        }
        events.forEach { (entity, reminders) ->
            dao.upsertEventWithReminders(entity.copy(id = 0), reminders)
            saveCustomRelationshipIfNeeded(entity.relationship)
        }
        rescheduleAllAlarmsAndRefreshWidget()
    }
}
