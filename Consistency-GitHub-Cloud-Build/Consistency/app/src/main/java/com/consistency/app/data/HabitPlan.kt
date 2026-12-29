package com.consistency.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habit_plans")
data class HabitPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Personal",
    val type: String = "YES_NO",
    val targetMinutes: Int = 0,
    val sessionsPerDay: Int = 1,
    val reminderMinutes: String = "540",
    val startDate: String,
    val durationDays: Int = 0,
    val paused: Boolean = false
)

@Entity(
    tableName = "habit_sessions",
    indices = [androidx.room.Index(value = ["habitId", "dateKey", "sessionIndex"], unique = true)]
)
data class HabitSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateKey: String,
    val sessionIndex: Int,
    val scheduledMinute: Int,
    val status: String = "PENDING",
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val actualMinutes: Int = 0
)
