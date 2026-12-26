package com.birthdayheadsup.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class EventWithRemindersRelation(
    @Embedded val event: EventEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "eventId"
    )
    val reminders: List<ReminderEntity>
)

@Dao
interface EventDao {
    @Transaction
    @Query("SELECT * FROM events ORDER BY month ASC, day ASC, name ASC")
    fun observeAllWithReminders(): Flow<List<EventWithRemindersRelation>>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    fun observeEventWithReminders(id: Long): Flow<EventWithRemindersRelation?>

    @Transaction
    @Query("SELECT * FROM events ORDER BY month ASC, day ASC, name ASC")
    suspend fun getAllWithRemindersOnce(): List<EventWithRemindersRelation>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventWithRemindersOnce(id: Long): EventWithRemindersRelation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :eventId")
    suspend fun deleteEventById(eventId: Long)

    @Query("UPDATE events SET isFavourite = :favourite, updatedAt = :updatedAt WHERE id = :eventId")
    suspend fun setFavourite(eventId: Long, favourite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM reminders WHERE eventId = :eventId")
    suspend fun deleteRemindersForEvent(eventId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderEntity>): List<Long>

    @Query("SELECT * FROM reminders WHERE eventId = :eventId")
    suspend fun getRemindersForEvent(eventId: Long): List<ReminderEntity>

    @Query("DELETE FROM events")
    suspend fun clearAllEvents()

    // Custom relationships
    @Query("SELECT * FROM custom_relationships ORDER BY label COLLATE NOCASE ASC")
    fun observeCustomRelationships(): Flow<List<CustomRelationshipEntity>>

    @Query("SELECT * FROM custom_relationships ORDER BY label COLLATE NOCASE ASC")
    suspend fun getCustomRelationshipsOnce(): List<CustomRelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomRelationship(entity: CustomRelationshipEntity): Long

    @Query("DELETE FROM custom_relationships WHERE id = :id")
    suspend fun deleteCustomRelationshipById(id: Long)

    @Query("DELETE FROM custom_relationships WHERE LOWER(label) = LOWER(:label)")
    suspend fun deleteCustomRelationshipByLabel(label: String)

    @Query("DELETE FROM custom_relationships")
    suspend fun clearCustomRelationships()

    @Transaction
    suspend fun upsertEventWithReminders(
        event: EventEntity,
        reminders: List<ReminderEntity>
    ): Long {
        val eventId = if (event.id == 0L) {
            insertEvent(event)
        } else {
            updateEvent(event)
            deleteRemindersForEvent(event.id)
            event.id
        }
        if (reminders.isNotEmpty()) {
            insertReminders(reminders.map { it.copy(id = 0, eventId = eventId) })
        }
        return eventId
    }
}
