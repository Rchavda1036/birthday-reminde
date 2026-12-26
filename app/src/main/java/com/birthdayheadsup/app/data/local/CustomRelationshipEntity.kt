package com.birthdayheadsup.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "custom_relationships",
    indices = [Index(value = ["label"], unique = true)]
)
data class CustomRelationshipEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)
