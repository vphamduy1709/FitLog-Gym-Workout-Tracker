package com.example.fitlog.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.fitlog.data.local.FitLogDatabase
import com.example.fitlog.data.network.createExerciseApiService
import com.example.fitlog.data.repository.DataStoreUserPreferencesRepository
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.NetworkExerciseRepository
import com.example.fitlog.data.repository.OfflineWorkoutRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository

private const val USER_PREFERENCES_NAME = "fitlog_preferences"

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = USER_PREFERENCES_NAME
)

/**
 * Manual Dependency Injection container (Lesson 8 & 9).
 * Cung cấp các Repository thật dùng chung cho toàn bộ ứng dụng:
 * - [NetworkExerciseRepository] gọi API `free-exercise-db` bằng Retrofit + Moshi (kèm cache RAM).
 * - [OfflineWorkoutRepository] lưu và đọc buổi tập từ Room Database.
 * - [DataStoreUserPreferencesRepository] lưu tùy chọn người dùng bằng Preferences DataStore.
 */
interface AppContainer {
    val exerciseRepository: ExerciseRepository
    val workoutRepository: WorkoutRepository
    val userPreferencesRepository: UserPreferencesRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val exerciseRepository: ExerciseRepository by lazy {
        NetworkExerciseRepository(createExerciseApiService())
    }

    override val workoutRepository: WorkoutRepository by lazy {
        OfflineWorkoutRepository(FitLogDatabase.getDatabase(context).workoutDao())
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(context.dataStore)
    }
}
