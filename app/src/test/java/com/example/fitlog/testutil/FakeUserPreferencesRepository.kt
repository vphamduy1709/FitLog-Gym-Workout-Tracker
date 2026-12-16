package com.example.fitlog.testutil

import com.example.fitlog.data.model.CustomRoutine
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory fake of the DataStore-backed preferences, so tests need no Android context. */
class FakeUserPreferencesRepository(
    defaultRestSeconds: Int = 60,
    isGridLayout: Boolean = false,
    initialThemeMode: ThemeMode = ThemeMode.SYSTEM,
    initialDynamicColor: Boolean = true,
    initialCustomRoutines: List<CustomRoutine> = emptyList()
) : UserPreferencesRepository {

    private val restSeconds = MutableStateFlow(defaultRestSeconds)
    private val gridLayout = MutableStateFlow(isGridLayout)
    private val themeModeState = MutableStateFlow(initialThemeMode)
    private val dynamicColorState = MutableStateFlow(initialDynamicColor)
    private val customRoutinesState = MutableStateFlow(initialCustomRoutines)

    override val defaultRestSeconds: Flow<Int> = restSeconds
    override val isGridLayout: Flow<Boolean> = gridLayout
    override val themeMode: Flow<ThemeMode> = themeModeState
    override val dynamicColor: Flow<Boolean> = dynamicColorState
    override val customRoutines: Flow<List<CustomRoutine>> = customRoutinesState

    override suspend fun saveDefaultRestSeconds(seconds: Int) {
        restSeconds.value = seconds
    }

    override suspend fun saveIsGridLayout(isGrid: Boolean) {
        gridLayout.value = isGrid
    }

    override suspend fun saveThemeMode(themeMode: ThemeMode) {
        themeModeState.value = themeMode
    }

    override suspend fun saveDynamicColor(enabled: Boolean) {
        dynamicColorState.value = enabled
    }

    override suspend fun saveCustomRoutines(routines: List<CustomRoutine>) {
        customRoutinesState.value = routines
    }
}
