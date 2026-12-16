package com.example.fitlog.ui.catalog

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    class MainDispatcherRule(
        val dispatcher: TestDispatcher = StandardTestDispatcher()
    ) : TestWatcher() {
        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }

    private class FakeCatalogExerciseRepository(
        var loader: suspend () -> List<Exercise>
    ) : ExerciseRepository {
        var loadCallCount: Int = 0
            private set

        override suspend fun getExercises(): List<Exercise> {
            loadCallCount++
            return loader()
        }

        override suspend fun getExerciseById(id: String): Exercise? =
            loader().firstOrNull { it.id == id }
    }

    private class FakeUserPreferencesRepository(
        initialIsGridLayout: Boolean = false,
        private val customGridFlow: Flow<Boolean>? = null
    ) : UserPreferencesRepository {
        private val restSecondsFlow = MutableStateFlow(60)
        private val gridLayoutFlow = MutableStateFlow(initialIsGridLayout)

        var savedGridValues: MutableList<Boolean> = mutableListOf()
            private set

        override val defaultRestSeconds: Flow<Int> = restSecondsFlow
        override val isGridLayout: Flow<Boolean> = customGridFlow ?: gridLayoutFlow

        override suspend fun saveDefaultRestSeconds(seconds: Int) {
            restSecondsFlow.value = seconds
        }

        override suspend fun saveIsGridLayout(isGrid: Boolean) {
            savedGridValues.add(isGrid)
            gridLayoutFlow.value = isGrid
        }
    }

    private val sampleExercises = listOf(
        Exercise(
            id = "bench_press",
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Barbell",
            imageUrl = "https://example.com/bench.jpg"
        ),
        Exercise(
            id = "incline_db_press",
            name = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Dumbbell",
            imageUrl = "https://example.com/incline.jpg"
        ),
        Exercise(
            id = "barbell_row",
            name = "Bent-Over Barbell Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Barbell"
        ),
        Exercise(
            id = "barbell_squat",
            name = "Barbell Back Squat",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Barbell"
        ),
        Exercise(
            id = "plank",
            name = "Forearm Plank",
            muscleGroup = MuscleGroup.CORE,
            equipment = "Bodyweight"
        )
    )

    @Test
    fun init_loadsExercises_transitionsFromLoadingToSuccess() = runTest(mainDispatcherRule.dispatcher) {
        // Arrange
        val exerciseRepo = FakeCatalogExerciseRepository {
            delay(100)
            sampleExercises
        }
        val prefsRepo = FakeUserPreferencesRepository(initialIsGridLayout = true)
        val viewModel = CatalogViewModel(exerciseRepo, prefsRepo)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Assert initial Loading state before repository completes
        runCurrent()
        assertEquals(CatalogUiState.Loading, viewModel.uiState.value)

        // Act
        advanceUntilIdle()

        // Assert Success state with persisted DataStore layout
        val state = viewModel.uiState.value as CatalogUiState.Success
        assertEquals(sampleExercises, state.exercises)
        assertEquals(sampleExercises.size, state.totalCount)
        assertTrue(state.isGridLayout)
        assertFalse(state.hasActiveFilter)
    }

    @Test
    fun combine_searchQueryAndMuscleGroupFilterChip_filtersReactively() =
        runTest(mainDispatcherRule.dispatcher) {
            // Arrange
            val exerciseRepo = FakeCatalogExerciseRepository { sampleExercises }
            val prefsRepo = FakeUserPreferencesRepository()
            val viewModel = CatalogViewModel(exerciseRepo, prefsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect()
            }
            advanceUntilIdle()

            // Act 1: Filter by MuscleGroup.CHEST
            viewModel.onMuscleGroupSelected(MuscleGroup.CHEST)
            advanceUntilIdle()

            // Assert 1
            val chestState = viewModel.uiState.value as CatalogUiState.Success
            assertEquals(listOf("bench_press", "incline_db_press"), chestState.exercises.map { it.id })
            assertEquals(MuscleGroup.CHEST, chestState.selectedMuscleGroup)
            assertTrue(chestState.hasActiveFilter)

            // Act 2: Combine with search query "dumbbell"
            viewModel.onSearchQueryChange("  dumbbell ")
            advanceUntilIdle()

            // Assert 2
            val combinedState = viewModel.uiState.value as CatalogUiState.Success
            assertEquals(listOf("incline_db_press"), combinedState.exercises.map { it.id })
            assertEquals(sampleExercises.size, combinedState.totalCount)

            // Act 3: Tap active FilterChip again toggles it off to null ("Tất cả")
            viewModel.onMuscleGroupSelected(MuscleGroup.CHEST)
            advanceUntilIdle()

            // Assert 3
            val toggledChipState = viewModel.uiState.value as CatalogUiState.Success
            assertNull(toggledChipState.selectedMuscleGroup)
            assertEquals(listOf("incline_db_press"), toggledChipState.exercises.map { it.id })

            // Act 4: Clear all filters
            viewModel.onClearFilters()
            advanceUntilIdle()

            // Assert 4
            val clearedState = viewModel.uiState.value as CatalogUiState.Success
            assertEquals(sampleExercises.size, clearedState.exercises.size)
            assertEquals("", clearedState.searchQuery)
            assertNull(clearedState.selectedMuscleGroup)
            assertFalse(clearedState.hasActiveFilter)
        }

    @Test
    fun onToggleLayout_persistsToDataStoreAndUpdatesUiState() =
        runTest(mainDispatcherRule.dispatcher) {
            // Arrange
            val exerciseRepo = FakeCatalogExerciseRepository { sampleExercises }
            val prefsRepo = FakeUserPreferencesRepository(initialIsGridLayout = false)
            val viewModel = CatalogViewModel(exerciseRepo, prefsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect()
            }
            advanceUntilIdle()

            assertFalse((viewModel.uiState.value as CatalogUiState.Success).isGridLayout)

            // Act 1: Toggle List -> Grid
            viewModel.onToggleLayout()
            advanceUntilIdle()

            // Assert 1
            assertTrue((viewModel.uiState.value as CatalogUiState.Success).isGridLayout)
            assertEquals(listOf(true), prefsRepo.savedGridValues)

            // Act 2: Toggle Grid -> List
            viewModel.onToggleLayout()
            advanceUntilIdle()

            // Assert 2
            assertFalse((viewModel.uiState.value as CatalogUiState.Success).isGridLayout)
            assertEquals(listOf(true, false), prefsRepo.savedGridValues)
        }

    @Test
    fun dataStoreReadIOException_fallsBackToListLayout() =
        runTest(mainDispatcherRule.dispatcher) {
            // Arrange
            val exerciseRepo = FakeCatalogExerciseRepository { sampleExercises }
            val failingPrefsRepo = FakeUserPreferencesRepository(
                customGridFlow = flow { throw IOException("Corrupted preferences") }
            )
            val viewModel = CatalogViewModel(exerciseRepo, failingPrefsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect()
            }

            // Act
            advanceUntilIdle()

            // Assert
            val state = viewModel.uiState.value as CatalogUiState.Success
            assertFalse(state.isGridLayout)
            assertEquals(sampleExercises.size, state.exercises.size)
        }

    @Test
    fun repositoryError_emitsErrorStateAndRetryRecovers() =
        runTest(mainDispatcherRule.dispatcher) {
            // Arrange
            var shouldFail = true
            val exerciseRepo = FakeCatalogExerciseRepository {
                if (shouldFail) {
                    throw IOException("Network unreachable")
                } else {
                    sampleExercises
                }
            }
            val prefsRepo = FakeUserPreferencesRepository()
            val viewModel = CatalogViewModel(exerciseRepo, prefsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect()
            }

            // Act 1: Initial load fails
            advanceUntilIdle()

            // Assert 1
            val errorState = viewModel.uiState.value as CatalogUiState.Error
            assertEquals("Network unreachable", errorState.message)
            assertEquals(1, exerciseRepo.loadCallCount)

            // Act 2: Retry succeeds
            shouldFail = false
            viewModel.retry()
            advanceUntilIdle()

            // Assert 2
            val recoveredState = viewModel.uiState.value as CatalogUiState.Success
            assertEquals(sampleExercises.size, recoveredState.exercises.size)
            assertEquals(2, exerciseRepo.loadCallCount)
        }

    @Test
    fun filterExercises_combinesKeywordAndMuscleGroupAccurately() {
        // Arrange & Act
        val chestBarbell = filterExercises(
            exercises = sampleExercises,
            query = "barbell",
            muscleGroup = MuscleGroup.CHEST
        )
        val nonMatchingCombo = filterExercises(
            exercises = sampleExercises,
            query = "squat",
            muscleGroup = MuscleGroup.CHEST
        )
        val localizedMuscleQuery = filterExercises(
            exercises = sampleExercises,
            query = "Bụng",
            muscleGroup = null
        )

        // Assert
        assertEquals(listOf("bench_press"), chestBarbell.map { it.id })
        assertTrue(nonMatchingCombo.isEmpty())
        assertEquals(listOf("plank"), localizedMuscleQuery.map { it.id })
    }

    @Test
    fun personalRecords_whenWorkoutSaved_emitsHeaviestWeightPerExercise() =
        runTest(mainDispatcherRule.dispatcher) {
            // Arrange
            val exerciseRepo = FakeCatalogExerciseRepository { sampleExercises }
            val prefsRepo = FakeUserPreferencesRepository()
            val workoutRepo = RecordingWorkoutRepository()
            val viewModel = CatalogViewModel(exerciseRepo, prefsRepo, workoutRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect()
            }
            advanceUntilIdle()

            // Act
            workoutRepo.saveWorkoutSession(
                session = WorkoutSession(
                    title = "Leg & Chest",
                    startTimeMillis = 1_000L,
                    durationSeconds = 1_800L,
                    totalVolumeKg = 1_100.0
                ),
                sets = listOf(
                    WorkoutSet(0L, 0L, "bench_press", "Barbell Bench Press", 1, 75.0, 6, true),
                    WorkoutSet(0L, 0L, "barbell_squat", "Barbell Back Squat", 1, 100.0, 5, true)
                )
            )
            advanceUntilIdle()

            // Assert
            val state = viewModel.uiState.value as CatalogUiState.Success
            assertEquals(75.0, state.personalRecords["bench_press"]?.maxWeightKg ?: 0.0, 0.001)
            assertEquals(100.0, state.personalRecords["barbell_squat"]?.maxWeightKg ?: 0.0, 0.001)
            assertNull(state.personalRecords["plank"])
        }
}
