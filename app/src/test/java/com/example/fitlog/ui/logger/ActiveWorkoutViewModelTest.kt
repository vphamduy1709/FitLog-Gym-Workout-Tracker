package com.example.fitlog.ui.logger

import androidx.lifecycle.viewModelScope
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    private fun TestScope.createViewModel(
        repository: ExerciseRepository = FakeExerciseRepository(listOf(benchPress, squat, curl))
    ) = ActiveWorkoutViewModel(
        exerciseRepository = repository,
        clock = { testScheduler.currentTime }
    ).also { createdViewModels += it }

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
}
