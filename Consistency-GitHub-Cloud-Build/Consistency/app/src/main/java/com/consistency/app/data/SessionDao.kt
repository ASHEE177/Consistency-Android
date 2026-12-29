package com.consistency.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM habit_plans WHERE paused = 0 ORDER BY id DESC")
    fun observePlans(): Flow<List<HabitPlan>>

    @Query("SELECT * FROM habit_plans ORDER BY id DESC")
    fun observeAllPlans(): Flow<List<HabitPlan>>

    @Insert
    suspend fun addPlan(plan: HabitPlan): Long

    @Update
    suspend fun updatePlan(plan: HabitPlan)

    @Query("DELETE FROM habit_plans WHERE id = :id")
    suspend fun deletePlan(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSessions(sessions: List<HabitSession>)

    @Query("SELECT * FROM habit_sessions WHERE dateKey = :date ORDER BY scheduledMinute")
    fun observeDay(date: String): Flow<List<HabitSession>>

    @Query("SELECT * FROM habit_sessions WHERE dateKey = :date ORDER BY scheduledMinute")
    suspend fun sessionsForDay(date: String): List<HabitSession>

    @Query("SELECT COUNT(*) FROM habit_sessions WHERE habitId = :habitId AND dateKey = :date")
    suspend fun sessionCount(habitId: Long, date: String): Int

    @Query("SELECT * FROM habit_sessions WHERE dateKey BETWEEN :from AND :to ORDER BY dateKey, scheduledMinute")
    fun observeRange(from: String, to: String): Flow<List<HabitSession>>

    @Query("SELECT * FROM habit_sessions WHERE id = :id LIMIT 1")
    suspend fun getSession(id: Long): HabitSession?

    @Update
    suspend fun updateSession(session: HabitSession)

    @Query("UPDATE habit_sessions SET status = 'FAILED' WHERE status IN ('PENDING', 'IN_PROGRESS') AND dateKey < :today")
    suspend fun failPastPending(today: String)

    @Query("SELECT * FROM habit_plans WHERE paused = 0")
    suspend fun activePlans(): List<HabitPlan>

    @Query("SELECT * FROM habit_plans WHERE id = :id LIMIT 1")
    suspend fun getPlan(id: Long): HabitPlan?

    @Query("SELECT * FROM habit_sessions WHERE status = 'IN_PROGRESS' AND dateKey = :date")
    suspend fun inProgressForDay(date: String): List<HabitSession>
}
