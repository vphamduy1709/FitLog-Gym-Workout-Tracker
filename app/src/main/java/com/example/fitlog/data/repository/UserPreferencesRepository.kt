package com.example.fitlog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Preferences DataStore repository (Lesson 9 - Part 3).
 * Persists lightweight user settings asynchronously via Kotlin Flow.
 */
interface UserPreferencesRepository {
    val defaultRestSeconds: Flow<Int>
    val isGridLayout: Flow<Boolean>

    suspend fun saveDefaultRestSeconds(seconds: Int)
    suspend fun saveIsGridLayout(isGrid: Boolean)
}

class DataStoreUserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    private companion object {
        val DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
        val IS_GRID_LAYOUT = booleanPreferencesKey("is_grid_layout")
    }

    override val defaultRestSeconds: Flow<Int> =
        dataStore.data.map { prefs -> prefs[DEFAULT_REST_SECONDS] ?: 60 }

    override val isGridLayout: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[IS_GRID_LAYOUT] ?: false }

    override suspend fun saveDefaultRestSeconds(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[DEFAULT_REST_SECONDS] = seconds
        }
    }

    override suspend fun saveIsGridLayout(isGrid: Boolean) {
        dataStore.edit { prefs ->
            prefs[IS_GRID_LAYOUT] = isGrid
        }
    }
}
