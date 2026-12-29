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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ConsistencyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val legacyRepository = HabitRepository(ConsistencyDatabase.getDatabase(application).habitDao())
    private val repository = SessionRepository(ConsistencyDatabase.getDatabase(application).sessionDao())
    private val currentDate = MutableStateFlow(LocalDate.now())

    val habits = legacyRepository.habits.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val plans = repository.plans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val today = currentDate.flatMapLatest { repository.day(it.toString()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val yesterday = currentDate.flatMapLatest { repository.day(it.minusDays(1).toString()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val week = currentDate.flatMapLatest { repository.range(it.minusDays(6).toString(), it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val month = currentDate.flatMapLatest { repository.range(it.withDayOfMonth(1).toString(), it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { viewModelScope.launch { repository.refreshToday() } }
    fun refreshDay() {
        val date = LocalDate.now()
        if (currentDate.value != date) {
            currentDate.value = date
            viewModelScope.launch { repository.refreshToday() }
        }
    }
    fun planFor(id: Long): HabitPlan? = plans.value.firstOrNull { it.id == id }

    fun addPlan(name: String, type: String, minutes: Int, times: List<Int>, duration: Int) {
        if (name.isBlank() || times.isEmpty()) return
        val sortedTimes = times.sorted()
        val plan = HabitPlan(name = name.trim(), type = type, targetMinutes = minutes,
            sessionsPerDay = sortedTimes.size, reminderMinutes = sortedTimes.joinToString(","),
            startDate = LocalDate.now().toString(), durationDays = duration)
        viewModelScope.launch {
            val id = repository.addPlan(plan)
            sortedTimes.forEachIndexed { index, minute -> ReminderScheduler.schedule(app, id, name.trim(), minute, index) }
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
    fun deletePlan(id: Long) { viewModelScope.launch {
        val plan = plans.value.firstOrNull { it.id == id }
        if (plan != null) repeat(plan.sessionsPerDay) { ReminderScheduler.cancel(app, id, it) }
        repository.deletePlan(id)
        refreshDay()
    } }
    fun addHabit(name: String, category: String = "Personal") {
        if (name.isNotBlank()) viewModelScope.launch { legacyRepository.add(name, category) }
    }
    fun toggleHabit(habit: Habit) { viewModelScope.launch { legacyRepository.toggle(habit) } }
    fun deleteHabit(id: Long) { viewModelScope.launch { legacyRepository.delete(id) } }
}
