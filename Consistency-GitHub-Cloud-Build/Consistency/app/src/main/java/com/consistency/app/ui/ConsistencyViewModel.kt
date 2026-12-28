package com.consistency.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.consistency.app.data.ConsistencyDatabase
import com.consistency.app.data.Habit
import com.consistency.app.data.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConsistencyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HabitRepository(
        ConsistencyDatabase.getDatabase(application).habitDao()
    )

    val habits = repository.habits.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun addHabit(name: String, category: String = "Personal") {
        if (name.isBlank()) return
        viewModelScope.launch { repository.add(name, category) }
    }

    fun toggleHabit(habit: Habit) {
        viewModelScope.launch { repository.toggle(habit) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}
