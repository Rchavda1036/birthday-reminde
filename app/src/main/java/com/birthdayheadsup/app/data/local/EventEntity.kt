package com.birthdayheadsup.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val eventType: String = "BIRTHDAY", // "BIRTHDAY" or "ANNIVERSARY"
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val hideAge: Boolean = false,
    val reminderHour: Int? = null,   // null defaults to 9:00 AM
    val reminderMinute: Int? = null, // null defaults to :00
    val photoPath: String? = null,   // private internal storage path
    val relationship: String = "Friend",
    val isFavourite: Boolean = false,
    val notes: String = "",
    val customMessage: String = "",
    val default7DayReminderEnabled: Boolean = true,
    val onDayReminderEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
