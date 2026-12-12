package com.example.fitlog.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.fitlog.data.local.FitLogDatabase
import com.example.fitlog.data.repository.DataStoreUserPreferencesRepository
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.FakeExerciseRepository
import com.example.fitlog.data.repository.FakeWorkoutRepository
import com.example.fitlog.data.repository.OfflineWorkoutRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository

private const val USER_PREFERENCES_NAME = "fitlog_preferences"

/**
 * DB-01: Room is ready but stays off until INT-01, so Home (HOME-01)
 * keeps the sample data from [FakeWorkoutRepository] during parallel development.
 * Logger (LOG-02) and History (HIS-01) only depend on [WorkoutRepository], so they work with either.
 * Flip to `true` to use [OfflineWorkoutRepository] (e.g. to check the tables in Database Inspector).
 */
private const val USE_ROOM_WORKOUT_REPOSITORY = false
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = USER_PREFERENCES_NAME
)

/**
 * Manual Dependency Injection container (Lesson 8 & 9).
 * In INT-01, swap FakeExerciseRepository -> NetworkExerciseRepository
 * and FakeWorkoutRepository -> OfflineWorkoutRepository (Room).
 */
interface AppContainer {
    val exerciseRepository: ExerciseRepository
    val workoutRepository: WorkoutRepository
    val userPreferencesRepository: UserPreferencesRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val exerciseRepository: ExerciseRepository by lazy {
        FakeExerciseRepository()
    }

    override val workoutRepository: WorkoutRepository by lazy {
        if (USE_ROOM_WORKOUT_REPOSITORY) {
            OfflineWorkoutRepository(FitLogDatabase.getDatabase(context).workoutDao())
        } else {
            FakeWorkoutRepository()
        }
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(context.dataStore)
    }
}
