package com.example.fitlog.ui.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.data.model.calculatePersonalRecords
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Immutable UI state for the Exercise Detail screen (CAT-03 & OPT-01).
 */
sealed interface ExerciseDetailUiState {
    data object Loading : ExerciseDetailUiState
    data class Success(
        val exercise: Exercise,
        val personalRecord: PersonalRecord? = null
    ) : ExerciseDetailUiState
    data object NotFound : ExerciseDetailUiState
    data class Error(val message: String) : ExerciseDetailUiState
}

/**
 * ViewModel for CAT-03 & OPT-01: reads `exerciseId` from Navigation Compose [SavedStateHandle]
 * (Lesson 7), loads the full [Exercise] details from [ExerciseRepository], and observes the user's
 * Personal Record from [WorkoutRepository].
 */
class ExerciseDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository? = null
) : ViewModel() {

    private val exerciseId: String = savedStateHandle
        .get<String>(EXERCISE_ID_ARG)
        ?.trim()
        .orEmpty()

    private val _uiState = MutableStateFlow<ExerciseDetailUiState>(ExerciseDetailUiState.Loading)
    val uiState: StateFlow<ExerciseDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadExercise()
    }

    fun retry() {
        loadExercise()
    }

    private fun loadExercise() {
        loadJob?.cancel()
        if (exerciseId.isEmpty()) {
            _uiState.value = ExerciseDetailUiState.NotFound
            return
        }

        loadJob = viewModelScope.launch {
            _uiState.value = ExerciseDetailUiState.Loading
            try {
                val exercise = exerciseRepository.getExerciseById(exerciseId)
                if (exercise == null) {
                    _uiState.value = ExerciseDetailUiState.NotFound
                } else if (workoutRepository == null) {
                    _uiState.value = ExerciseDetailUiState.Success(exercise = exercise)
                } else {
                    workoutRepository.getAllSessionsWithSetsStream().collect { sessions ->
                        val pr = sessions.calculatePersonalRecords()[exercise.id]
                        _uiState.value = ExerciseDetailUiState.Success(
                            exercise = exercise,
                            personalRecord = pr
                        )
                    }
                }
            } catch (e: CancellationException) {
                // Giữ nguyên cơ chế hủy coroutine khi người dùng bấm Thử lại hoặc thoát màn hình.
                throw e
            } catch (e: IOException) {
                val rawMessage = e.message
                val errorMessage = if (rawMessage.isNullOrBlank()) {
                    DEFAULT_ERROR_MESSAGE
                } else {
                    rawMessage
                }
                _uiState.value = ExerciseDetailUiState.Error(errorMessage)
            } catch (e: Exception) {
                _uiState.value = ExerciseDetailUiState.Error(DEFAULT_ERROR_MESSAGE)
            }
        }
    }

    companion object {
        const val EXERCISE_ID_ARG = "exerciseId"
        internal const val DEFAULT_ERROR_MESSAGE =
            "Không thể tải chi tiết bài tập. Vui lòng kiểm tra kết nối mạng và thử lại."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as FitLogApplication
                val container = application.container
                ExerciseDetailViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    exerciseRepository = container.exerciseRepository,
                    workoutRepository = container.workoutRepository
                )
            }
        }
    }
}
