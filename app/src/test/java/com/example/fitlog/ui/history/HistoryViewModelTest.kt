package com.example.fitlog.ui.history

import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val utc = TimeZone.getTimeZone("UTC")

    private fun session(title: String, startTimeMillis: Long) = WorkoutSession(
        title = title,
        startTimeMillis = startTimeMillis,
        durationSeconds = 2_700L,
        totalVolumeKg = 1_000.0
    )

    private fun set(exerciseId: String, setNumber: Int) = WorkoutSet(
        exerciseId = exerciseId,
        exerciseName = exerciseId,
        setNumber = setNumber,
        weightKg = 50.0,
        reps = 10,
        isCompleted = true
    )

    /** `WhileSubscribed` only starts the upstream Flow while someone collects `uiState`. */
    private fun TestScope.collectUiState(viewModel: HistoryViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun uiState_beforeAnyCollector_isLoading() = runTest {
        // Arrange
        val viewModel = HistoryViewModel(RecordingWorkoutRepository(), utc)

        // Act
        val state = viewModel.uiState.value

        // Assert
        assertEquals(HistoryUiState.Loading, state)
    }

    @Test
    fun uiState_noSavedSessions_isEmpty() = runTest {
        // Arrange
        val viewModel = HistoryViewModel(RecordingWorkoutRepository(), utc)

        // Act
        collectUiState(viewModel)

        // Assert
        assertEquals(HistoryUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun uiState_savedSessions_listsNewestFirstWithExerciseCount() = runTest {
        // Arrange
        val repository = RecordingWorkoutRepository()
        repository.saveWorkoutSession(session("Old", 1_000L), listOf(set("squat", 1)))
        repository.saveWorkoutSession(
            session("New", 86_400_000L),
            listOf(set("bench_press", 1), set("bench_press", 2), set("row", 1))
        )
        val viewModel = HistoryViewModel(repository, utc)

        // Act
        collectUiState(viewModel)

        // Assert
        val state = viewModel.uiState.value
        assertTrue(state is HistoryUiState.Success)
        val sessions = (state as HistoryUiState.Success).sessions
        assertEquals(listOf("New", "Old"), sessions.map { it.title })
        assertEquals(listOf(2, 1), sessions.map { it.exerciseCount })
        assertEquals("02/01/1970 00:00", sessions[0].dateText)
        assertEquals("45 phút", sessions[0].durationText)
    }

    @Test
    fun uiState_sessionDeleted_updatesListWithoutReloading() = runTest {
        // Arrange
        val repository = RecordingWorkoutRepository()
        val keptId = repository.saveWorkoutSession(session("Kept", 1_000L), listOf(set("squat", 1)))
        val deletedId = repository.saveWorkoutSession(session("Deleted", 2_000L), listOf(set("row", 1)))
        val viewModel = HistoryViewModel(repository, utc)
        collectUiState(viewModel)

        // Act
        repository.deleteSession(deletedId)
        runCurrent()

        // Assert
        val sessions = (viewModel.uiState.value as HistoryUiState.Success).sessions
        assertEquals(listOf(keptId), sessions.map { it.sessionId })
    }
}
