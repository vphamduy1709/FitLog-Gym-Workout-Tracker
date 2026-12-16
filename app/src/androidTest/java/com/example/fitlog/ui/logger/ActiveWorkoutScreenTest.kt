package com.example.fitlog.ui.logger

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.ui.logger.components.LoggerTestTags
import com.example.fitlog.ui.theme.FitlogTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI Tests (TEST-02, mô hình AAA - Lesson 5) cho màn Active Workout Logger.
 */
@RunWith(AndroidJUnit4::class)
class ActiveWorkoutScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val createdViewModels = mutableListOf<ActiveWorkoutViewModel>()

    private val benchPress = Exercise(
        id = "bench_press",
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Barbell"
    )

    private class FakeExerciseRepository(
        private val exercises: List<Exercise>
    ) : ExerciseRepository {
        override suspend fun getExercises(): List<Exercise> = exercises

        override suspend fun getExerciseById(id: String): Exercise? =
            exercises.firstOrNull { it.id == id }
    }

    private class FakeWorkoutRepository : WorkoutRepository {
        private val sessions = MutableStateFlow<List<WorkoutSessionWithSets>>(emptyList())

        override fun getAllSessionsStream(): Flow<List<WorkoutSession>> =
            sessions.map { list -> list.map { it.session } }

        override fun getAllSessionsWithSetsStream(): Flow<List<WorkoutSessionWithSets>> = sessions

        override fun getSessionWithSetsStream(sessionId: Long): Flow<WorkoutSessionWithSets?> =
            sessions.map { list -> list.firstOrNull { it.session.sessionId == sessionId } }

        override suspend fun saveWorkoutSession(session: WorkoutSession, sets: List<WorkoutSet>): Long = 1L

        override suspend fun deleteSession(sessionId: Long) = Unit
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val restSeconds = MutableStateFlow(60)
        private val gridLayout = MutableStateFlow(false)

        override val defaultRestSeconds: Flow<Int> = restSeconds
        override val isGridLayout: Flow<Boolean> = gridLayout

        override suspend fun saveDefaultRestSeconds(seconds: Int) {
            restSeconds.value = seconds
        }

        override suspend fun saveIsGridLayout(isGrid: Boolean) {
            gridLayout.value = isGrid
        }
    }

    private fun createViewModelWithBenchPress(): ActiveWorkoutViewModel {
        val viewModel = ActiveWorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(listOf(benchPress)),
            workoutRepository = FakeWorkoutRepository(),
            userPreferencesRepository = FakeUserPreferencesRepository()
        )
        createdViewModels += viewModel
        viewModel.addExercise(benchPress)
        return viewModel
    }

    @After
    fun tearDown() {
        createdViewModels.forEach { it.viewModelScope.cancel() }
        createdViewModels.clear()
    }

    @Test
    fun clickAddSet_increasesDisplayedSetRows() {
        // Arrange
        val viewModel = createViewModelWithBenchPress()
        composeTestRule.setContent {
            FitlogTheme {
                ActiveWorkoutScreen(
                    onWorkoutSaved = {},
                    viewModel = viewModel
                )
            }
        }
        composeTestRule.onAllNodesWithTag(LoggerTestTags.SET_ROW).assertCountEquals(1)

        // Act
        composeTestRule.onNodeWithTag(LoggerTestTags.ADD_SET_BUTTON).performClick()

        // Assert
        composeTestRule.onAllNodesWithTag(LoggerTestTags.SET_ROW).assertCountEquals(2)
    }

    @Test
    fun tickSetCompleted_showsRestTimerBar() {
        // Arrange
        val viewModel = createViewModelWithBenchPress()
        composeTestRule.setContent {
            FitlogTheme {
                ActiveWorkoutScreen(
                    onWorkoutSaved = {},
                    viewModel = viewModel
                )
            }
        }
        composeTestRule.onNodeWithTag(LoggerTestTags.REST_TIMER_BAR).assertDoesNotExist()

        // Act
        composeTestRule.onNodeWithTag(LoggerTestTags.SET_COMPLETED_CHECKBOX).performClick()

        // Assert
        composeTestRule.onNodeWithTag(LoggerTestTags.REST_TIMER_BAR).assertIsDisplayed()
        composeTestRule.onNodeWithTag(LoggerTestTags.REST_TIMER_REMAINING).assertIsDisplayed()
    }
}
