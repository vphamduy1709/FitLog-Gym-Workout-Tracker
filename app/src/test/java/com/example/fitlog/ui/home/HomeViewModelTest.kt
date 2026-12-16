package com.example.fitlog.ui.home

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.testutil.FakeUserPreferencesRepository
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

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

    @Test
    fun themeAndDynamicColor_updatesPersistToPreferencesAndReflectInUiState() = runTest {
        // Arrange
        val prefs = FakeUserPreferencesRepository()
        val viewModel = HomeViewModel(
            workoutRepository = RecordingWorkoutRepository(),
            userPreferencesRepository = prefs,
            currentTimeProvider = { nowMillis }
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // Act: bật Dark Mode bằng nút toggle nhanh và tắt Dynamic Color
        viewModel.toggleDarkTheme(currentlyDark = false)
        viewModel.setDynamicColor(enabled = false)
        runCurrent()

        // Assert
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertFalse(viewModel.uiState.value.dynamicColor)

        // Act: bấm toggle lần nữa chuyển về Light Mode
        viewModel.toggleDarkTheme(currentlyDark = true)
        runCurrent()

        // Assert
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
    }

    @Test
    fun customRoutine_createValidateSaveAndDelete_persistsAndUpdatesHomeUiState() = runTest {
        // Arrange
        val sampleExercises = listOf(
            Exercise("bench_press", "Barbell Bench Press", MuscleGroup.CHEST, "Barbell"),
            Exercise("plank", "Forearm Plank", MuscleGroup.CORE, "Bodyweight")
        )
        val exerciseRepo = object : ExerciseRepository {
            override suspend fun getExercises(): List<Exercise> = sampleExercises
            override suspend fun getExerciseById(id: String): Exercise? =
                sampleExercises.firstOrNull { it.id == id }
        }
        val prefs = FakeUserPreferencesRepository()
        val viewModel = HomeViewModel(
            workoutRepository = RecordingWorkoutRepository(),
            userPreferencesRepository = prefs,
            exerciseRepository = exerciseRepo,
            currentTimeProvider = { nowMillis }
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // Act 1: Mở BottomSheet tạo Routine và thử lưu khi chưa nhập tên
        viewModel.openCreateRoutineSheet()
        runCurrent()
        viewModel.saveCustomRoutine()
        runCurrent()

        // Assert 1: Báo lỗi thiếu tên Routine
        assertTrue(viewModel.uiState.value.routineCreator.isOpen)
        assertEquals(2, viewModel.uiState.value.routineCreator.filteredExercises.size)
        assertEquals(ROUTINE_EMPTY_TITLE_ERROR, viewModel.uiState.value.routineCreator.validationError)

        // Act 2: Nhập tên nhưng chưa chọn bài tập
        viewModel.updateRoutineTitle("  Ngực & Bụng yêu thích  ")
        viewModel.saveCustomRoutine()
        runCurrent()

        // Assert 2: Báo lỗi chưa chọn bài tập
        assertEquals(ROUTINE_NO_EXERCISE_ERROR, viewModel.uiState.value.routineCreator.validationError)

        // Act 3: Chọn 2 bài tập và lưu Routine (để trống mô tả để tự sinh theo nhóm cơ)
        viewModel.toggleRoutineExercise(sampleExercises[0])
        viewModel.toggleRoutineExercise(sampleExercises[1])
        viewModel.saveCustomRoutine()
        runCurrent()

        // Assert 3: Sheet đóng lại, Routine mới xuất hiện trên Trang chủ và tìm được qua findPresetRoutineById
        assertFalse(viewModel.uiState.value.routineCreator.isOpen)
        assertEquals(1, viewModel.uiState.value.customRoutines.size)
        val savedRoutine = viewModel.uiState.value.customRoutines.single()
        assertEquals("Ngực & Bụng yêu thích", savedRoutine.title)
        assertEquals("Ngực - Bụng", savedRoutine.subtitle)
        assertEquals(listOf("bench_press", "plank"), savedRoutine.exerciseIds)
        assertTrue(savedRoutine.isCustom)
        assertEquals(
            savedRoutine,
            findPresetRoutineById(savedRoutine.id, viewModel.uiState.value.customRoutines)
        )

        // Act 4: Xóa Routine cá nhân vừa tạo
        viewModel.deleteCustomRoutine(savedRoutine.id)
        runCurrent()

        // Assert 4: Danh sách Routine cá nhân rỗng, 4 Preset mặc định vẫn giữ nguyên
        assertTrue(viewModel.uiState.value.customRoutines.isEmpty())
        assertEquals(4, viewModel.uiState.value.presetRoutines.size)
    }

    @Test
    fun openCreateRoutineSheet_networkError_showsErrorAndRetryLoadsExercises() = runTest {
        // Arrange
        var shouldFail = true
        val sample = listOf(Exercise("squat", "Barbell Squat", MuscleGroup.LEGS, "Barbell"))
        val exerciseRepo = object : ExerciseRepository {
            override suspend fun getExercises(): List<Exercise> {
                if (shouldFail) throw IOException("Mất mạng")
                return sample
            }
            override suspend fun getExerciseById(id: String): Exercise? = null
        }
        val viewModel = HomeViewModel(
            workoutRepository = RecordingWorkoutRepository(),
            userPreferencesRepository = FakeUserPreferencesRepository(),
            exerciseRepository = exerciseRepo,
            currentTimeProvider = { nowMillis }
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // Act 1
        viewModel.openCreateRoutineSheet()
        runCurrent()
        val errorAfterOpen = viewModel.uiState.value.routineCreator.loadError

        // Act 2
        shouldFail = false
        viewModel.retryLoadRoutineExercises()
        runCurrent()

        // Assert
        assertEquals("Mất mạng", errorAfterOpen)
        assertNull(viewModel.uiState.value.routineCreator.loadError)
        assertEquals(sample, viewModel.uiState.value.routineCreator.filteredExercises)
    }
}
