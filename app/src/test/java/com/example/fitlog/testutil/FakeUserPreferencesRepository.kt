package com.example.fitlog.testutil

import com.example.fitlog.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory fake of the DataStore-backed preferences, so tests need no Android context. */
class FakeUserPreferencesRepository(
    defaultRestSeconds: Int = 60,
    isGridLayout: Boolean = false
) : UserPreferencesRepository {

    private val restSeconds = MutableStateFlow(defaultRestSeconds)
    private val gridLayout = MutableStateFlow(isGridLayout)

    override val defaultRestSeconds: Flow<Int> = restSeconds
    override val isGridLayout: Flow<Boolean> = gridLayout

    override suspend fun saveDefaultRestSeconds(seconds: Int) {
        restSeconds.value = seconds
    }

    override suspend fun saveIsGridLayout(isGrid: Boolean) {
        gridLayout.value = isGrid
    }
}
