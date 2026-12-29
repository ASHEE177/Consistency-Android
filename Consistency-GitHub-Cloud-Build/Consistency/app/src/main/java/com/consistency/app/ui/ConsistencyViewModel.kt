package com.consistency.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.consistency.app.data.ConsistencyDatabase
import com.consistency.app.data.Habit
import com.consistency.app.data.HabitRepository
import com.consistency.app.data.HabitPlan
import com.consistency.app.data.HabitSession
import com.consistency.app.data.SessionRepository
import com.consistency.app.reminders.ReminderScheduler
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConsistencyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val db = ConsistencyDatabase.getDatabase(application)
    private val legacyRepository = HabitRepository(db.habitDao())
    private val repository = SessionRepository(db.sessionDao())

    val habits = legacyRepository.habits.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val plans = repository.plans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val today = repository.day(LocalDate.now().toString()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val yesterday = repository.day(LocalDate.now().minusDays(1).toString()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val week = repository.range(LocalDate.now().minusDays(6).toString(), LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val month = repository.range(LocalDate.now().withDayOfMonth(1).toString(), LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { refreshDay() }
    fun refreshDay() { viewModelScope.launch { repository.refreshToday() } }
    fun planFor(id: Long): HabitPlan? = plans.value.firstOrNull { it.id == id }

    fun addPlan(name: String, type: String, minutes: Int, times: List<Int>, duration: Int) {
        if (name.isBlank() || times.isEmpty()) return
        val plan = HabitPlan(
            name = name.trim(), type = type, targetMinutes = minutes,
            sessionsPerDay = times.size, reminderMinutes = times.sorted().joinToString(","),
            startDate = LocalDate.now().toString(), durationDays = duration
        )
        viewModelScope.launch {
            val id = repository.addPlan(plan)
            times.sorted().forEachIndexed { index, minute ->
                ReminderScheduler.schedule(app, id, name.trim(), minute, index)
            }
            repository.refreshToday()
        }
    }

    fun complete(session: HabitSession, actualMinutes: Int = 0) {
        viewModelScope.launch {
            repository.updateSession(session.copy(status = "COMPLETED", completedAt = System.currentTimeMillis(), actualMinutes = actualMinutes))
        }
    }
    fun start(session: HabitSession) {
        viewModelScope.launch { repository.updateSession(session.copy(status = "IN_PROGRESS", startedAt = System.currentTimeMillis())) }
    }
    fun deletePlan(id: Long) { viewModelScope.launch { repository.deletePlan(id); refreshDay() } }

    fun addHabit(name: String, category: String = "Personal") {
        if (name.isNotBlank()) viewModelScope.launch { legacyRepository.add(name, category) }
    }
    fun toggleHabit(habit: Habit) { viewModelScope.launch { legacyRepository.toggle(habit) } }
    fun deleteHabit(id: Long) { viewModelScope.launch { legacyRepository.delete(id) } }
}
