package com.consistency.app.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val dao: SessionDao) {
    val plans = dao.observeAllPlans()
    fun day(date: String): Flow<List<HabitSession>> = dao.observeDay(date)
    fun range(from: String, to: String): Flow<List<HabitSession>> = dao.observeRange(from, to)

    suspend fun addPlan(plan: HabitPlan): Long = dao.addPlan(plan)
    suspend fun deletePlan(id: Long) = dao.deletePlan(id)

    suspend fun refreshToday() {
        val today = LocalDate.now()
        dao.failPastPending(today.toString())
        val sessions = mutableListOf<HabitSession>()
        dao.activePlans().forEach { plan ->
            val start = LocalDate.parse(plan.startDate)
            val age = java.time.temporal.ChronoUnit.DAYS.between(start, today)
            if (today >= start && (plan.durationDays == 0 || age < plan.durationDays)) {
                val times = plan.reminderMinutes.split(",").mapNotNull { it.toIntOrNull() }
                repeat(plan.sessionsPerDay) { index ->
                    sessions += HabitSession(
                        habitId = plan.id, dateKey = today.toString(), sessionIndex = index,
                        scheduledMinute = times.getOrElse(index) { 540 }
                    )
                }
            }
        }
        if (sessions.isNotEmpty()) dao.addSessions(sessions)
    }

    suspend fun updateSession(session: HabitSession) = dao.updateSession(session)
    suspend fun session(id: Long) = dao.getSession(id)
}
