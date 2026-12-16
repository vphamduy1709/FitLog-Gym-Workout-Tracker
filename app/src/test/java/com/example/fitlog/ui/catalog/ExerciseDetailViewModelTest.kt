package com.example.fitlog.ui.catalog

import androidx.lifecycle.SavedStateHandle
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import androidx.lifecycle.viewModelScope

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeDetailExerciseRepository(
        var loader: suspend (String) -> Exercise?
    ) : ExerciseRepository {
        var lookupCount: Int = 0
            private set

        override suspend fun getExercises(): List<Exercise> = emptyList()

        override suspend fun getExerciseById(id: String): Exercise? {
            lookupCount++
            return loader(id)
        }
    }

    private val benchPress = Exercise(
        id = "bench_press",
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Barbell",
        imageUrl = "https://example.com/bench.jpg",
        instructions = listOf(
            "Nằm ngửa trên ghế phẳng, hai chân đặt vững trên sàn.",
            "Hạ thanh đòn xuống giữa ngực rồi đẩy thẳng lên."
        )
    )

    private fun savedStateFor(exerciseId: String?): SavedStateHandle =
        if (exerciseId != null) {
            SavedStateHandle(mapOf(ExerciseDetailViewModel.EXERCISE_ID_ARG to exerciseId))
        } else {
            SavedStateHandle()
        }

    @Test
    fun init_existingExercise_transitionsFromLoadingToSuccess() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Arrange
            val repo = FakeDetailExerciseRepository { id ->
                delay(100)
                if (id == benchPress.id) benchPress else null
            }
            val viewModel = ExerciseDetailViewModel(savedStateFor("bench_press"), repo)

            // Assert initial Loading state before repository finishes
            runCurrent()
            assertEquals(ExerciseDetailUiState.Loading, viewModel.uiState.value)

            // Act
            advanceUntilIdle()

            // Assert
            assertEquals(ExerciseDetailUiState.Success(benchPress), viewModel.uiState.value)
            assertEquals(1, repo.lookupCount)
        }

    @Test
    fun init_unknownExerciseId_setsNotFoundState() = runTest(mainDispatcherRule.testDispatcher) {
        // Arrange
        val repo = FakeDetailExerciseRepository { null }
        val viewModel = ExerciseDetailViewModel(savedStateFor("missing_id"), repo)

        // Act
        advanceUntilIdle()

        // Assert
        assertEquals(ExerciseDetailUiState.NotFound, viewModel.uiState.value)
        assertEquals(1, repo.lookupCount)
    }

    @Test
    fun init_blankExerciseId_setsNotFoundWithoutCallingRepository() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Arrange
            val repo = FakeDetailExerciseRepository { benchPress }
            val viewModel = ExerciseDetailViewModel(savedStateFor("   "), repo)

            // Act
            advanceUntilIdle()

            // Assert
            assertEquals(ExerciseDetailUiState.NotFound, viewModel.uiState.value)
            assertEquals(0, repo.lookupCount)
        }

    @Test
    fun retry_afterNetworkError_recoversToSuccess() = runTest(mainDispatcherRule.testDispatcher) {
        // Arrange
        var shouldFail = true
        val repo = FakeDetailExerciseRepository {
            if (shouldFail) {
                throw IOException("Mất kết nối mạng")
            }
            benchPress
        }
        val viewModel = ExerciseDetailViewModel(savedStateFor("bench_press"), repo)
        advanceUntilIdle()

        assertEquals(ExerciseDetailUiState.Error("Mất kết nối mạng"), viewModel.uiState.value)

        // Act
        shouldFail = false
        viewModel.retry()
        advanceUntilIdle()

        // Assert
        assertEquals(ExerciseDetailUiState.Success(benchPress), viewModel.uiState.value)
        assertEquals(2, repo.lookupCount)
    }

    @Test
    fun init_withWorkoutRepository_emitsPersonalRecordForExercise() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Arrange
            val exerciseRepo = FakeDetailExerciseRepository { benchPress }
            val workoutRepo = RecordingWorkoutRepository()
            workoutRepo.saveWorkoutSession(
                session = WorkoutSession(
                    title = "Push Day",
                    startTimeMillis = 1_000L,
                    durationSeconds = 1_800L,
                    totalVolumeKg = 640.0
                ),
                sets = listOf(
                    WorkoutSet(0L, 0L, "bench_press", "Barbell Bench Press", 1, 80.0, 8, true)
                )
            )
            val viewModel = ExerciseDetailViewModel(
                savedStateHandle = savedStateFor("bench_press"),
                exerciseRepository = exerciseRepo,
                workoutRepository = workoutRepo
            )

            // Act
            runCurrent()

            // Assert
            val state = viewModel.uiState.value as ExerciseDetailUiState.Success
            assertNotNull(state.personalRecord)
            assertEquals(80.0, state.personalRecord!!.maxWeightKg, 0.001)
            assertEquals(8, state.personalRecord!!.repsAtMaxWeight)
            viewModel.viewModelScope.cancel()
        }
}
