package com.consistency.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Personal",
    val completedToday: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
