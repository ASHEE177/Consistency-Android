package com.consistency.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Habit::class], version = 1, exportSchema = false)
abstract class ConsistencyDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile private var INSTANCE: ConsistencyDatabase? = null

        fun getDatabase(context: Context): ConsistencyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ConsistencyDatabase::class.java,
                    "consistency_database"
                ).build().also { INSTANCE = it }
            }
    }
}
