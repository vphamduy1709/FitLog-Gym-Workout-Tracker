package com.example.fitlog.ui.home

import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val nowMillis = 20L * 24 * 60 * 60 * 1000 // Mốc thời gian cố định để test ổn định
    private val oneDayMillis = 24L * 60 * 60 * 1000

    @Test
    fun calculateWeeklyStats_emptyList_returnsZeros() {
        // Arrange
        val sessions = emptyList<WorkoutSessionWithSets>()

        // Act
        val stats = calculateWeeklyStats(sessions = sessions, nowMillis = nowMillis)

        // Assert
        assertEquals(WeeklyStats(sessionCount = 0, totalVolumeKg = 0.0, totalSets = 0), stats)
    }

    @Test
    fun calculateWeeklyStats_filtersLastSevenDaysAndComputesVolumeAndSets() {
        // Arrange
        val recentSession = WorkoutSessionWithSets(
            session = WorkoutSession(
                sessionId = 1L,
                title = "Push Day",
                startTimeMillis = nowMillis - oneDayMillis,
                durationSeconds = 2_700L,
                totalVolumeKg = 0.0
            ),
            sets = listOf(
                WorkoutSet(1L, 1L, "bench_press", "Bench Press", 1, 60.0, 10, isCompleted = true),
                WorkoutSet(2L, 1L, "plank", "Plank", 1, 0.0, 1, isCompleted = true),
                WorkoutSet(3L, 1L, "bench_press", "Bench Press", 2, 60.0, 10, isCompleted = false)
            )
        )
        val oldSession = WorkoutSessionWithSets(
            session = WorkoutSession(
                sessionId = 2L,
                title = "Old Session",
                startTimeMillis = nowMillis - (8 * oneDayMillis),
                durationSeconds = 1_800L,
                totalVolumeKg = 500.0
            ),
            sets = listOf(
                WorkoutSet(4L, 2L, "squat", "Squat", 1, 50.0, 10, isCompleted = true)
            )
        )

        // Act
        val stats = calculateWeeklyStats(
            sessions = listOf(recentSession, oldSession),
            nowMillis = nowMillis
        )

        // Assert
        assertEquals(1, stats.sessionCount)
        assertEquals(600.0, stats.totalVolumeKg, 0.001)
        assertEquals(2, stats.totalSets)
    }

    @Test
    fun uiState_whenSessionSavedAndDeleted_updatesWeeklyStatsAndKeepsFourPresets() = runTest {
        // Arrange
        val repository = RecordingWorkoutRepository()
        val viewModel = HomeViewModel(
            workoutRepository = repository,
            currentTimeProvider = { nowMillis }
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // Act: lưu thêm 1 buổi tập mới trong tuần
        val savedId = repository.saveWorkoutSession(
            session = WorkoutSession(
                title = "Pull Day",
                startTimeMillis = nowMillis - oneDayMillis,
                durationSeconds = 2_400L,
                totalVolumeKg = 800.0
            ),
            sets = listOf(
                WorkoutSet(0L, 0L, "barbell_row", "Barbell Row", 1, 40.0, 10, isCompleted = true),
                WorkoutSet(0L, 0L, "barbell_row", "Barbell Row", 2, 40.0, 10, isCompleted = true)
            )
        )
        runCurrent()

        // Assert
        val afterSave = viewModel.uiState.value
        assertEquals(4, afterSave.presetRoutines.size)
        assertEquals(
            listOf("Push Day", "Pull Day", "Leg Day", "Full Body"),
            afterSave.presetRoutines.map { it.title }
        )
        assertEquals(1, afterSave.weeklyStats.sessionCount)
        assertEquals(800.0, afterSave.weeklyStats.totalVolumeKg, 0.001)
        assertEquals(2, afterSave.weeklyStats.totalSets)

        // Act: xóa buổi tập vừa lưu
        repository.deleteSession(savedId)
        runCurrent()

        // Assert
        assertEquals(WeeklyStats(), viewModel.uiState.value.weeklyStats)
    }

    @Test
    fun formatVolumeKg_formatsWholeAndDecimalNumbers() {
        // Arrange & Act & Assert
        assertEquals("2400", formatVolumeKg(2400.0))
        assertEquals("1250.5", formatVolumeKg(1250.5))
    }

    @Test
    fun defaultPresetRoutines_haveMatchingIdsAndNamesAndLookupByIdWorks() {
        // Arrange & Act & Assert
        assertEquals(4, DEFAULT_PRESET_ROUTINES.size)
        DEFAULT_PRESET_ROUTINES.forEach { routine ->
            assertEquals(routine.exerciseIds.size, routine.exerciseNames.size)
            assertEquals(routine, findPresetRoutineById(routine.id))
        }
        assertEquals(null, findPresetRoutineById(null))
        assertEquals(null, findPresetRoutineById("unknown_preset"))
    }
}
