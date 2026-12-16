package com.example.fitlog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.fitlog.data.model.CustomRoutine
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.data.model.decodeCustomRoutinesJson
import com.example.fitlog.data.model.encodeCustomRoutinesJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Preferences DataStore repository (Lesson 9 - Part 3).
 * Persists lightweight user settings and custom workout routines asynchronously via Kotlin Flow.
 */
interface UserPreferencesRepository {
    val defaultRestSeconds: Flow<Int>
    val isGridLayout: Flow<Boolean>
    val themeMode: Flow<ThemeMode>
        get() = flowOf(ThemeMode.SYSTEM)
    val dynamicColor: Flow<Boolean>
        get() = flowOf(true)
    val customRoutines: Flow<List<CustomRoutine>>
        get() = flowOf(emptyList())

    suspend fun saveDefaultRestSeconds(seconds: Int)
    suspend fun saveIsGridLayout(isGrid: Boolean)
    suspend fun saveThemeMode(themeMode: ThemeMode) {}
    suspend fun saveDynamicColor(enabled: Boolean) {}
    suspend fun saveCustomRoutines(routines: List<CustomRoutine>) {}
}

class DataStoreUserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    private companion object {
        val DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
        val IS_GRID_LAYOUT = booleanPreferencesKey("is_grid_layout")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CUSTOM_ROUTINES_JSON = stringPreferencesKey("custom_routines_json")
    }

    override val defaultRestSeconds: Flow<Int> =
        dataStore.data.map { prefs -> prefs[DEFAULT_REST_SECONDS] ?: 60 }

    override val isGridLayout: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[IS_GRID_LAYOUT] ?: false }

    override val themeMode: Flow<ThemeMode> =
        dataStore.data.map { prefs -> ThemeMode.fromStorageValue(prefs[THEME_MODE]) }

    override val dynamicColor: Flow<Boolean> =
        dataStore.data.map { prefs -> prefs[DYNAMIC_COLOR] ?: true }

    override val customRoutines: Flow<List<CustomRoutine>> =
        dataStore.data.map { prefs -> decodeCustomRoutinesJson(prefs[CUSTOM_ROUTINES_JSON]) }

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

    override suspend fun saveThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE] = themeMode.name
        }
    }

    override suspend fun saveDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[DYNAMIC_COLOR] = enabled
        }
    }

    override suspend fun saveCustomRoutines(routines: List<CustomRoutine>) {
        dataStore.edit { prefs ->
            prefs[CUSTOM_ROUTINES_JSON] = encodeCustomRoutinesJson(routines)
        }
    }
}
