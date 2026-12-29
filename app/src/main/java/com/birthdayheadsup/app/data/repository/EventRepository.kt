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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class EventRepository(
    private val context: Context,
    private val dao: EventDao
) {
    val allEvents: Flow<List<EventWithReminders>> = dao.observeAllWithReminders()
        .map { list -> list.map { EventWithReminders(it.event, it.reminders) } }
        .flowOn(Dispatchers.IO)

    val customRelationships: Flow<List<CustomRelationshipEntity>> = dao.observeCustomRelationships()
        .flowOn(Dispatchers.IO)

    fun observeEvent(id: Long): Flow<EventWithReminders?> = dao.observeEventWithReminders(id)
        .map { rel -> rel?.let { EventWithReminders(it.event, it.reminders) } }
        .flowOn(Dispatchers.IO)

    suspend fun getAllEventsOnce(): List<EventWithReminders> = withContext(Dispatchers.IO) {
        dao.getAllWithRemindersOnce().map { EventWithReminders(it.event, it.reminders) }
    }

    suspend fun getEventOnce(id: Long): EventWithReminders? = withContext(Dispatchers.IO) {
        dao.getEventWithRemindersOnce(id)?.let { EventWithReminders(it.event, it.reminders) }
    }

    suspend fun getCustomRelationshipsOnce(): List<CustomRelationshipEntity> = withContext(Dispatchers.IO) {
        dao.getCustomRelationshipsOnce()
    }

    suspend fun saveCustomRelationshipIfNeeded(label: String) = withContext(Dispatchers.IO) {
        val trimmed = label.trim()
        if (RelationshipCatalog.isCustom(trimmed)) {
            dao.insertCustomRelationship(CustomRelationshipEntity(label = trimmed))
        }
    }

    suspend fun deleteCustomRelationship(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCustomRelationshipById(id)
    }

    suspend fun upsertEvent(
        event: EventEntity,
        reminders: List<ReminderEntity>,
        previousPhotoPath: String? = null
    ): Long = withContext(Dispatchers.IO) {
        // Cancel OLD custom reminder alarms BEFORE Room replaces reminder IDs to prevent ghost alerts
        if (event.id != 0L) {
            val oldReminders = dao.getRemindersForEvent(event.id)
            AlarmScheduler.cancelEvent(context, event.id, oldReminders)
        }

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
        savedId
    }

    suspend fun toggleFavourite(eventId: Long, newValue: Boolean) = withContext(Dispatchers.IO) {
        dao.setFavourite(eventId, newValue)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun deleteEvent(event: EventEntity) = withContext(Dispatchers.IO) {
        AlarmScheduler.cancelEvent(context, event.id, dao.getRemindersForEvent(event.id))
        PhotoStorage.deletePhoto(event.photoPath)
        dao.deleteEvent(event)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun rescheduleAllAlarmsAndRefreshWidget() = withContext(Dispatchers.IO) {
        val events = getAllEventsOnce()
        AlarmScheduler.rescheduleAll(context, events)
        WidgetUpdater.refreshAll(context)
    }

    suspend fun replaceAllData(
        events: List<Pair<EventEntity, List<ReminderEntity>>>,
        customRelationships: List<String>
    ) = withContext(Dispatchers.IO) {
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
