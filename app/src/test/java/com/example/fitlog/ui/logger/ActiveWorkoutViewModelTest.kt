package com.example.fitlog.ui.logger

import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.testutil.FakeUserPreferencesRepository
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import com.example.fitlog.ui.home.HomeViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveWorkoutViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val benchPress = Exercise("bench_press", "Barbell Bench Press", MuscleGroup.CHEST, "Barbell")
    private val squat = Exercise("barbell_squat", "Barbell Back Squat", MuscleGroup.LEGS, "Barbell")
    private val curl = Exercise("dumbbell_curl", "Dumbbell Bicep Curl", MuscleGroup.ARMS, "Dumbbell")

    private class FakeExerciseRepository(
        private val exercises: List<Exercise>,
        var failure: IOException? = null
    ) : ExerciseRepository {
        var getExercisesCalls = 0
            private set

        override suspend fun getExercises(): List<Exercise> {
            getExercisesCalls++
            failure?.let { throw it }
            return exercises
        }

        override suspend fun getExerciseById(id: String): Exercise? =
            exercises.firstOrNull { it.id == id }
    }

    private val createdViewModels = mutableListOf<ActiveWorkoutViewModel>()

    private val workoutRepository = RecordingWorkoutRepository()
    private val preferences = FakeUserPreferencesRepository(defaultRestSeconds = 90)

    /** Creates the ViewModel and lets its DataStore collector deliver the first value. */
    private fun TestScope.createViewModel(
        repository: ExerciseRepository = FakeExerciseRepository(listOf(benchPress, squat, curl))
    ) = ActiveWorkoutViewModel(
        exerciseRepository = repository,
        workoutRepository = workoutRepository,
        userPreferencesRepository = preferences,
        clock = { testScheduler.currentTime }
    ).also {
        createdViewModels += it
        runCurrent()
    }

    /** Adds bench press with one set of [weight] x [reps] and optionally ticks it. */
    private fun ActiveWorkoutViewModel.logBenchSet(
        weight: String,
        reps: String,
        completed: Boolean = true
    ): Long {
        if (state.exercises.none { it.exerciseId == "bench_press" }) addExercise(benchPress) else addSet("bench_press")
        val setId = setsOf("bench_press").last().id
        updateWeight("bench_press", setId, weight)
        updateReps("bench_press", setId, reps)
        if (completed) toggleSetCompleted("bench_press", setId, true)
        return setId
    }

    /**
     * The elapsed timer loops forever in `viewModelScope` on the test scheduler,
     * so the scope must be cancelled before `runTest` finishes, otherwise the test never ends.
     */
    private fun runLoggerTest(body: suspend TestScope.() -> Unit) = runTest(timeout = 10.seconds) {
        try {
            body()
        } finally {
            createdViewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private val ActiveWorkoutViewModel.state get() = uiState.value

    private fun ActiveWorkoutViewModel.setsOf(exerciseId: String): List<SetInput> =
        state.exercises.first { it.exerciseId == exerciseId }.sets

    // region Exercises & sets

    @Test
    fun addExercise_firstExercise_addsOneEmptySetAndStartsWorkout() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()

        // Act
        viewModel.addExercise(benchPress)

        // Assert
        val exercise = viewModel.state.exercises.single()
        assertEquals("bench_press", exercise.exerciseId)
        assertEquals(1, exercise.sets.size)
        assertEquals("", exercise.sets.first().weightText)
        assertEquals("", exercise.sets.first().repsText)
        assertTrue(viewModel.state.isStarted)
    }

    @Test
    fun addExercise_sameExerciseTwice_keepsSingleEntry() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)

        // Act
        viewModel.addExercise(benchPress)

        // Assert
        assertEquals(1, viewModel.state.exercises.size)
    }

    @Test
    fun addSet_afterFilledSet_copiesPreviousWeightAndReps() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        val firstSet = viewModel.setsOf("bench_press").first()
        viewModel.updateWeight("bench_press", firstSet.id, "60")
        viewModel.updateReps("bench_press", firstSet.id, "10")
        viewModel.toggleSetCompleted("bench_press", firstSet.id, true)

        // Act
        viewModel.addSet("bench_press")

        // Assert
        val sets = viewModel.setsOf("bench_press")
        assertEquals(2, sets.size)
        assertEquals("60", sets[1].weightText)
        assertEquals("10", sets[1].repsText)
        assertFalse(sets[1].isCompleted)
        assertNotEquals(sets[0].id, sets[1].id)
    }

    @Test
    fun removeSet_middleSet_keepsOtherSetsInOrder() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        viewModel.addSet("bench_press")
        viewModel.addSet("bench_press")
        val (first, middle, last) = viewModel.setsOf("bench_press")

        // Act
        viewModel.removeSet("bench_press", middle.id)

        // Assert
        assertEquals(listOf(first.id, last.id), viewModel.setsOf("bench_press").map { it.id })
    }

    @Test
    fun updateWeightAndReps_invalidCharacters_storesSanitizedText() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        val setId = viewModel.setsOf("bench_press").first().id

        // Act
        viewModel.updateWeight("bench_press", setId, "62,5kg")
        viewModel.updateReps("bench_press", setId, "1a2")

        // Assert
        val set = viewModel.setsOf("bench_press").first()
        assertEquals("62.5", set.weightText)
        assertEquals("12", set.repsText)
    }

    @Test
    fun toggleSetCompleted_onlyChangesTargetSet() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        viewModel.addExercise(squat)
        val benchSetId = viewModel.setsOf("bench_press").first().id

        // Act
        viewModel.toggleSetCompleted("bench_press", benchSetId, true)

        // Assert
        assertTrue(viewModel.setsOf("bench_press").first().isCompleted)
        assertFalse(viewModel.setsOf("barbell_squat").first().isCompleted)
    }

    // endregion

    // region Elapsed timer

    @Test
    fun elapsedTime_beforeAnyExercise_staysZero() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()

        // Act
        advanceTimeBy(5_000L)
        runCurrent()

        // Assert
        assertFalse(viewModel.state.isStarted)
        assertEquals(0L, viewModel.state.elapsedSeconds)
    }

    @Test
    fun elapsedTime_threeSecondsAfterFirstExercise_showsThreeSeconds() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        runCurrent()

        // Act
        advanceTimeBy(3_000L)
        runCurrent()

        // Assert
        assertEquals(3L, viewModel.state.elapsedSeconds)
    }

    // endregion

    // region Exercise picker

    @Test
    fun openExercisePicker_repositorySucceeds_showsLoadingThenAllExercises() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()

        // Act
        viewModel.openExercisePicker()
        val stateWhileLoading = viewModel.state.picker
        runCurrent()

        // Assert
        assertEquals(ExercisePickerState.Loading, stateWhileLoading)
        val picker = viewModel.state.picker as ExercisePickerState.Success
        assertEquals(3, picker.results.size)
    }

    @Test
    fun openExercisePicker_repositoryFails_showsErrorThenRetrySucceeds() = runLoggerTest {
        // Arrange
        val repository = FakeExerciseRepository(
            exercises = listOf(benchPress),
            failure = IOException("Không thể kết nối mạng.")
        )
        val viewModel = createViewModel(repository)
        viewModel.openExercisePicker()
        runCurrent()
        val errorState = viewModel.state.picker

        // Act
        repository.failure = null
        viewModel.retryLoadExercises()
        runCurrent()

        // Assert
        assertEquals(ExercisePickerState.Error("Không thể kết nối mạng."), errorState)
        assertTrue(viewModel.state.picker is ExercisePickerState.Success)
    }

    @Test
    fun updatePickerQuery_partialNameDifferentCase_filtersResults() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.openExercisePicker()
        runCurrent()

        // Act
        viewModel.updatePickerQuery("  BARBELL ")

        // Assert
        val picker = viewModel.state.picker as ExercisePickerState.Success
        assertEquals(listOf("bench_press", "barbell_squat"), picker.results.map { it.id })
    }

    @Test
    fun addExercise_fromOpenPicker_closesPicker() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.openExercisePicker()
        runCurrent()

        // Act
        viewModel.addExercise(curl)

        // Assert
        assertEquals(ExercisePickerState.Hidden, viewModel.state.picker)
    }

    @Test
    fun openExercisePicker_secondTime_reusesLoadedExercises() = runLoggerTest {
        // Arrange
        val repository = FakeExerciseRepository(listOf(benchPress, squat))
        val viewModel = createViewModel(repository)
        viewModel.openExercisePicker()
        runCurrent()
        viewModel.dismissExercisePicker()

        // Act
        viewModel.openExercisePicker()
        runCurrent()

        // Assert
        assertEquals(1, repository.getExercisesCalls)
        assertTrue(viewModel.state.picker is ExercisePickerState.Success)
    }

    // endregion
    // region Rest timer

    @Test
    fun toggleSetCompleted_tickSet_startsRestTimerWithDataStoreSeconds() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        val setId = viewModel.setsOf("bench_press").first().id

        // Act
        viewModel.toggleSetCompleted("bench_press", setId, true)

        // Assert
        assertEquals(RestTimerState(remainingSeconds = 90, totalSeconds = 90), viewModel.state.restTimer)
    }

    @Test
    fun toggleSetCompleted_untickSet_doesNotStartRestTimer() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.addExercise(benchPress)
        val setId = viewModel.setsOf("bench_press").first().id

        // Act
        viewModel.toggleSetCompleted("bench_press", setId, false)

        // Assert
        assertNull(viewModel.state.restTimer)
    }

    @Test
    fun restTimer_afterThreeSeconds_countsDown() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()

        // Act
        advanceTimeBy(3_000L)
        runCurrent()

        // Assert
        assertEquals(87, viewModel.state.restTimer?.remainingSeconds)
    }

    @Test
    fun restTimer_whenTimeIsUp_hidesTimer() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()

        // Act
        advanceTimeBy(90_000L)
        runCurrent()

        // Assert
        assertNull(viewModel.state.restTimer)
    }

    @Test
    fun addRestTime_runningTimer_addsFifteenSecondsToRemainingAndTotal() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()
        advanceTimeBy(10_000L)
        runCurrent()

        // Act
        viewModel.addRestTime()
        advanceTimeBy(1_000L)
        runCurrent()

        // Assert
        assertEquals(RestTimerState(remainingSeconds = 94, totalSeconds = 105), viewModel.state.restTimer)
    }

    @Test
    fun skipRest_runningTimer_hidesTimerAndStaysHidden() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()

        // Act
        viewModel.skipRest()
        advanceTimeBy(5_000L)
        runCurrent()

        // Assert
        assertNull(viewModel.state.restTimer)
    }

    @Test
    fun selectRestDuration_120_savesToDataStoreAndUsesItForNextRest() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()

        // Act
        viewModel.selectRestDuration(120)
        runCurrent()
        viewModel.logBenchSet("60", "10")

        // Assert
        assertEquals(120, viewModel.state.defaultRestSeconds)
        assertEquals(120, viewModel.state.restTimer?.totalSeconds)
    }

    // endregion

    // region Finish workout

    @Test
    fun finishWorkout_noCompletedSet_showsErrorAndSavesNothing() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10", completed = false)

        // Act
        viewModel.finishWorkout()
        runCurrent()

        // Assert
        assertEquals(NO_COMPLETED_SET_ERROR, viewModel.state.finishError)
        assertTrue(workoutRepository.savedSessions.isEmpty())
        assertEquals(1, viewModel.state.exercises.size)
    }

    @Test
    fun finishWorkout_completedSets_savesSessionWithVolumeDurationAndCompletedSetsOnly() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        viewModel.logBenchSet("62.5", "8")
        viewModel.logBenchSet("65", "5", completed = false)
        advanceTimeBy(600_000L)

        // Act
        viewModel.finishWorkout()
        runCurrent()

        // Assert
        val saved = workoutRepository.savedSessions.single()
        assertEquals(1_100.0, saved.session.totalVolumeKg, 0.001)
        assertEquals(600L, saved.session.durationSeconds)
        assertEquals(0L, saved.session.startTimeMillis)
        assertTrue(saved.session.title.startsWith("Buổi tập "))
        assertEquals(listOf(1, 2), saved.sets.map { it.setNumber })
        assertTrue(saved.sets.all { it.isCompleted })
    }

    @Test
    fun finishWorkout_saveSucceeds_resetsLoggerAndExposesSavedSessionId() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()

        // Act
        viewModel.finishWorkout()
        runCurrent()
        advanceTimeBy(5_000L)
        runCurrent()

        // Assert
        val state = viewModel.state
        assertEquals(1L, state.savedSessionId)
        assertTrue(state.exercises.isEmpty())
        assertFalse(state.isStarted)
        assertEquals(0L, state.elapsedSeconds)
        assertNull(state.restTimer)
        assertFalse(state.isSaving)
        assertEquals(90, state.defaultRestSeconds)
    }

    @Test
    fun onWorkoutSavedHandled_afterSave_clearsSavedSessionId() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        viewModel.finishWorkout()
        runCurrent()

        // Act
        viewModel.onWorkoutSavedHandled()

        // Assert
        assertNull(viewModel.state.savedSessionId)
    }

    @Test
    fun finishWorkout_saveFails_keepsWorkoutAndShowsError() = runLoggerTest {
        // Arrange
        workoutRepository.failure = IllegalStateException("disk full")
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")

        // Act
        viewModel.finishWorkout()
        runCurrent()

        // Assert
        assertEquals(SAVE_FAILED_ERROR, viewModel.state.finishError)
        assertFalse(viewModel.state.isSaving)
        assertNull(viewModel.state.savedSessionId)
        assertEquals(1, viewModel.state.exercises.size)
    }

    // endregion

    // region Preset routine (INT-01)

    @Test
    fun startPresetRoutine_loadsMatchingExercisesSetsTitleAndStartsTimer() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()

        // Act
        viewModel.startPresetRoutine(
            title = "Push Day",
            exerciseIds = listOf("barbell_squat", "bench_press")
        )
        runCurrent()
        advanceTimeBy(4_000L)
        runCurrent()

        // Assert
        val state = viewModel.state
        assertEquals("Push Day", state.workoutTitle)
        assertFalse(state.isLoadingPreset)
        assertNull(state.presetError)
        assertTrue(state.isStarted)
        assertEquals(4L, state.elapsedSeconds)
        assertEquals(listOf("barbell_squat", "bench_press"), state.exercises.map { it.exerciseId })
        assertTrue(state.exercises.all { it.sets.size == 1 })
    }

    @Test
    fun finishWorkout_startedFromPreset_savesWithPresetTitleAndClearsTitle() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.startPresetRoutine(
            title = "Push Day",
            exerciseIds = listOf("bench_press")
        )
        runCurrent()
        val setId = viewModel.setsOf("bench_press").first().id
        viewModel.updateWeight("bench_press", setId, "80")
        viewModel.updateReps("bench_press", setId, "8")
        viewModel.toggleSetCompleted("bench_press", setId, true)

        // Act
        viewModel.finishWorkout()
        runCurrent()

        // Assert
        val saved = workoutRepository.savedSessions.single()
        assertEquals("Push Day", saved.session.title)
        assertEquals(640.0, saved.session.totalVolumeKg, 0.001)
        assertNull(viewModel.state.workoutTitle)
    }

    @Test
    fun startPresetRoutine_repositoryFails_showsErrorThenRetrySucceeds() = runLoggerTest {
        // Arrange
        val repository = FakeExerciseRepository(
            exercises = listOf(benchPress, squat),
            failure = IOException("Không thể kết nối mạng.")
        )
        val viewModel = createViewModel(repository)
        viewModel.startPresetRoutine(title = "Push Day", exerciseIds = listOf("bench_press"))
        runCurrent()
        val errorMessage = viewModel.state.presetError

        // Act
        repository.failure = null
        viewModel.retryLoadPreset()
        runCurrent()

        // Assert
        assertEquals("Không thể kết nối mạng.", errorMessage)
        assertNull(viewModel.state.presetError)
        assertEquals("Push Day", viewModel.state.workoutTitle)
        assertEquals(listOf("bench_press"), viewModel.state.exercises.map { it.exerciseId })
    }

    @Test
    fun startPresetRoutine_whileAnotherWorkoutActive_replacesWorkoutAndStopsRestTimer() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        viewModel.logBenchSet("60", "10")
        runCurrent()

        // Act
        viewModel.startPresetRoutine(title = "Leg Day", exerciseIds = listOf("barbell_squat"))
        runCurrent()

        // Assert
        assertEquals("Leg Day", viewModel.state.workoutTitle)
        assertEquals(listOf("barbell_squat"), viewModel.state.exercises.map { it.exerciseId })
        assertNull(viewModel.state.restTimer)
    }

    @Test
    fun finishPresetWorkout_updatesHomeWeeklyStatsThroughSharedRepository() = runLoggerTest {
        // Arrange
        val loggerViewModel = createViewModel()
        val homeViewModel = HomeViewModel(
            workoutRepository = workoutRepository,
            currentTimeProvider = { testScheduler.currentTime }
        )
        val collector = backgroundScope.launch { homeViewModel.uiState.collect {} }
        runCurrent()
        assertEquals(0, homeViewModel.uiState.value.weeklyStats.sessionCount)

        // Act: nạp Preset, hoàn thành 2 hiệp rồi lưu buổi tập
        loggerViewModel.startPresetRoutine(
            title = "Push Day",
            exerciseIds = listOf("bench_press", "dumbbell_curl")
        )
        runCurrent()
        val benchSetId = loggerViewModel.setsOf("bench_press").first().id
        loggerViewModel.updateWeight("bench_press", benchSetId, "60")
        loggerViewModel.updateReps("bench_press", benchSetId, "10")
        loggerViewModel.toggleSetCompleted("bench_press", benchSetId, true)

        val curlSetId = loggerViewModel.setsOf("dumbbell_curl").first().id
        loggerViewModel.updateWeight("dumbbell_curl", curlSetId, "12.5")
        loggerViewModel.updateReps("dumbbell_curl", curlSetId, "12")
        loggerViewModel.toggleSetCompleted("dumbbell_curl", curlSetId, true)

        loggerViewModel.finishWorkout()
        runCurrent()

        // Assert: thống kê tuần ở Home tự động nhảy đúng số buổi, volume và số hiệp
        val stats = homeViewModel.uiState.value.weeklyStats
        assertEquals(1, stats.sessionCount)
        assertEquals(750.0, stats.totalVolumeKg, 0.001)
        assertEquals(2, stats.totalSets)
        collector.cancel()
    }

    @Test
    fun finishWorkout_updatesPersonalRecordsInActiveWorkoutUiState() = runLoggerTest {
        // Arrange
        val viewModel = createViewModel()
        assertTrue(viewModel.state.personalRecords.isEmpty())

        // Act: nâng Bench Press 85 kg x 5 reps và hoàn thành buổi tập
        viewModel.logBenchSet("85", "5", completed = true)
        viewModel.finishWorkout()
        runCurrent()

        // Assert: kỷ lục cá nhân (OPT-01) được cập nhật tự động từ WorkoutRepository
        val benchRecord = viewModel.state.personalRecords["bench_press"]
        assertEquals(85.0, benchRecord?.maxWeightKg ?: 0.0, 0.001)
        assertEquals(5, benchRecord?.repsAtMaxWeight)
    }

    // endregion
}
