package com.consistency.app.data

class HabitRepository(private val dao: HabitDao) {
    val habits = dao.observeHabits()
    suspend fun add(name: String, category: String) =
        dao.insert(Habit(name = name.trim(), category = category))
    suspend fun toggle(habit: Habit) =
        dao.update(habit.copy(completedToday = !habit.completedToday))
    suspend fun delete(id: Long) = dao.deleteById(id)
}
