package com.consistency.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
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
        val now = System.currentTimeMillis()
        dao.inProgressForDay(today.toString()).forEach { session ->
            val plan = dao.getPlan(session.habitId)
            val started = session.startedAt
            if (plan != null && started != null && plan.targetMinutes > 0 &&
                now >= started + plan.targetMinutes * 60_000L) {
                dao.updateSession(session.copy(status = "COMPLETED", completedAt = now, actualMinutes = plan.targetMinutes))
            }
        }
        val missing = mutableListOf<HabitSession>()
        dao.activePlans().forEach { plan ->
            val start = LocalDate.parse(plan.startDate)
            if (today >= start) {
                val finalDate = if (plan.durationDays == 0) today else minOf(today, start.plusDays(plan.durationDays.toLong() - 1))
                var date = start
                val times = plan.reminderMinutes.split(",").mapNotNull { it.toIntOrNull() }
                while (date <= finalDate) {
                    if (dao.sessionCount(plan.id, date.toString()) < plan.sessionsPerDay) {
                        repeat(plan.sessionsPerDay) { index ->
                            missing += HabitSession(
                                habitId = plan.id, dateKey = date.toString(), sessionIndex = index,
                                scheduledMinute = times.getOrElse(index) { 540 }
                            )
                        }
                    }
                    date = date.plusDays(1)
                }
            }
        }
        if (missing.isNotEmpty()) dao.addSessions(missing)
    }

    suspend fun updateSession(session: HabitSession) = dao.updateSession(session)
    suspend fun session(id: Long) = dao.getSession(id)
}
