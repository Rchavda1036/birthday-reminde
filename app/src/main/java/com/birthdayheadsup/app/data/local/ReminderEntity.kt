package com.birthdayheadsup.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("eventId")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val eventId: Long,
    val offsetType: String, // "DAYS_BEFORE", "HOURS_BEFORE", "ON_DAY"
    val offsetAmount: Int = 0,
    val customHour: Int? = null,
    val customMinute: Int? = null,
    val enabled: Boolean = true
)
