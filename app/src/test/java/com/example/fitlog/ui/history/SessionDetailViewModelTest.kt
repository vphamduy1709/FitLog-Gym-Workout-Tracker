package com.example.fitlog.ui.history

import androidx.lifecycle.SavedStateHandle
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.testutil.MainDispatcherRule
import com.example.fitlog.testutil.RecordingWorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SessionDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val utc = TimeZone.getTimeZone("UTC")

    /** Delete always fails, like a Room error would; everything else goes to [delegate]. */
    private class FailingDeleteRepository(
        private val delegate: RecordingWorkoutRepository
    ) : WorkoutRepository by delegate {
        override suspend fun deleteSession(sessionId: Long) {
            throw IllegalStateException("disk I/O error")
        }
    }

    private suspend fun RecordingWorkoutRepository.savePushDay(): Long = saveWorkoutSession(
        session = WorkoutSession(
            title = "Push Day",
            startTimeMillis = 0L,
            durationSeconds = 2_700L,
            totalVolumeKg = 1_480.0
        ),
        sets = listOf(
            WorkoutSet(exerciseId = "bench_press", exerciseName = "Bench Press", setNumber = 1,
                weightKg = 60.0, reps = 10, isCompleted = true),
            WorkoutSet(exerciseId = "push_up", exerciseName = "Push Up", setNumber = 1,
                weightKg = 0.0, reps = 20, isCompleted = true),
            WorkoutSet(exerciseId = "bench_press", exerciseName = "Bench Press", setNumber = 2,
                weightKg = 62.5, reps = 8, isCompleted = true)
        )
    )

    private fun viewModelFor(sessionId: Long, repository: WorkoutRepository) = SessionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf(SessionDetailViewModel.SESSION_ID_ARG to sessionId)),
        workoutRepository = repository,
        timeZone = utc
    )

    private fun TestScope.collectUiState(viewModel: SessionDetailViewModel) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun uiState_existingSession_groupsSetsByExercise() = runTest {
        // Arrange
        val repository = RecordingWorkoutRepository()
        val sessionId = repository.savePushDay()
        val viewModel = viewModelFor(sessionId, repository)

        // Act
        collectUiState(viewModel)

        // Assert
        val detail = (viewModel.uiState.value as SessionDetailUiState.Success).detail
        assertEquals("Push Day", detail.title)
        assertEquals(listOf("bench_press", "push_up"), detail.exercises.map { it.exerciseId })
        assertEquals(listOf(1, 2), detail.exercises[0].sets.map { it.setNumber })
        assertEquals(62.5, detail.personalRecords["bench_press"]?.maxWeightKg ?: 0.0, 0.001)
        assertTrue(detail.shareText.startsWith("FitLog - Push Day"))
    }

    @Test
    fun uiState_unknownSessionId_isNotFound() = runTest {
        // Arrange
        val viewModel = viewModelFor(sessionId = 42L, repository = RecordingWorkoutRepository())

        // Act
        collectUiState(viewModel)

        // Assert
        assertEquals(SessionDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun deleteSession_removesSessionAndStateBecomesNotFound() = runTest {
        // Arrange
        val repository = RecordingWorkoutRepository()
        val sessionId = repository.savePushDay()
        val viewModel = viewModelFor(sessionId, repository)
        collectUiState(viewModel)

        // Act
        viewModel.deleteSession()
        runCurrent()

        // Assert
        assertTrue(repository.savedSessions.isEmpty())
        assertEquals(SessionDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun deleteSession_repositoryFails_keepsSessionAndShowsError() = runTest {
        // Arrange
        val recording = RecordingWorkoutRepository()
        val sessionId = recording.savePushDay()
        val viewModel = viewModelFor(sessionId, FailingDeleteRepository(recording))
        collectUiState(viewModel)

        // Act
        viewModel.deleteSession()
        runCurrent()

        // Assert
        val state = viewModel.uiState.value as SessionDetailUiState.Success
        assertEquals(DELETE_FAILED_ERROR, state.errorMessage)
        assertFalse(state.isDeleting)
        assertEquals(1, recording.savedSessions.size)
    }
}
