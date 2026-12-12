package com.example.fitlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.fitlog.data.local.entity.WorkoutSessionEntity
import com.example.fitlog.data.local.entity.WorkoutSetEntity

private const val DATABASE_NAME = "fitlog_database"

/**
 * Room database of the app (Lesson 9).
 * A single instance is shared across the whole process (Singleton with `@Volatile` + `synchronized`).
 */
@Database(
    entities = [WorkoutSessionEntity::class, WorkoutSetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FitLogDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: FitLogDatabase? = null

        fun getDatabase(context: Context): FitLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitLogDatabase::class.java,
                    DATABASE_NAME
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
