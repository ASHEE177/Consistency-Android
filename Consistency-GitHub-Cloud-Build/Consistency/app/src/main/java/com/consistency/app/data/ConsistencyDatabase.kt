package com.consistency.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Habit::class, HabitPlan::class, HabitSession::class], version = 2, exportSchema = false)
abstract class ConsistencyDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile private var INSTANCE: ConsistencyDatabase? = null
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS habit_plans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, type TEXT NOT NULL, targetMinutes INTEGER NOT NULL, sessionsPerDay INTEGER NOT NULL, reminderMinutes TEXT NOT NULL, startDate TEXT NOT NULL, durationDays INTEGER NOT NULL, paused INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS habit_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, habitId INTEGER NOT NULL, dateKey TEXT NOT NULL, sessionIndex INTEGER NOT NULL, scheduledMinute INTEGER NOT NULL, status TEXT NOT NULL, startedAt INTEGER, completedAt INTEGER, actualMinutes INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_sessions_habitId_dateKey_sessionIndex ON habit_sessions(habitId, dateKey, sessionIndex)")
            }
        }

        fun getDatabase(context: Context): ConsistencyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, ConsistencyDatabase::class.java, "consistency_database"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}
