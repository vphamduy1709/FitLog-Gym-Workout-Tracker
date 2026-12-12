package com.example.fitlog.ui.logger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.repository.ExerciseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

private const val TICK_MILLIS = 1_000L
private const val DEFAULT_LOAD_ERROR = "Không tải được danh sách bài tập."

/**
 * ViewModel of the Active Workout Logger (Lesson 7: survives configuration changes,
 * exposes an immutable [StateFlow] of [ActiveWorkoutUiState]; Lesson 8: coroutine timer).
 *
 * @param clock current time in millis, injectable so tests can use virtual time.
 */
class ActiveWorkoutViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    private var nextSetId = 1L
    private var timerJob: Job? = null
    private var pickerJob: Job? = null
    private var allExercises: List<Exercise>? = null

    // region Exercise picker (ModalBottomSheet)

    fun openExercisePicker() {
        val cached = allExercises
        if (cached != null) {
            _uiState.update { it.copy(picker = ExercisePickerState.Success("", cached)) }
        } else {
            loadExercises()
        }
    }

    fun retryLoadExercises() = loadExercises()

    fun dismissExercisePicker() {
        pickerJob?.cancel()
        _uiState.update { it.copy(picker = ExercisePickerState.Hidden) }
    }

    fun updatePickerQuery(query: String) {
        val source = allExercises ?: return
        _uiState.update { state ->
            if (state.picker !is ExercisePickerState.Success) return@update state
            state.copy(picker = ExercisePickerState.Success(query, source.filterByName(query)))
        }
    }

    private fun loadExercises() {
        pickerJob?.cancel()
        _uiState.update { it.copy(picker = ExercisePickerState.Loading) }
        pickerJob = viewModelScope.launch {
            val newPicker = try {
                val exercises = exerciseRepository.getExercises()
                allExercises = exercises
                ExercisePickerState.Success("", exercises)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                ExercisePickerState.Error(e.message ?: DEFAULT_LOAD_ERROR)
            }
            _uiState.update { state ->
                if (state.picker == ExercisePickerState.Hidden) state else state.copy(picker = newPicker)
            }
        }
    }

    // endregion

    // region Exercises & sets

    /**
     * Adds [exercise] with one empty set and closes the picker.
     * Adding an exercise that is already in the workout is ignored.
     * The elapsed timer starts with the first exercise.
     */
    fun addExercise(exercise: Exercise) {
        _uiState.update { state ->
            val alreadyAdded = state.exercises.any { it.exerciseId == exercise.id }
            val exercises = if (alreadyAdded) {
                state.exercises
            } else {
                state.exercises + LoggedExercise(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    sets = listOf(SetInput(id = nextSetId++))
                )
            }
            state.copy(
                exercises = exercises,
                picker = ExercisePickerState.Hidden,
                startTimeMillis = state.startTimeMillis ?: clock()
            )
        }
        pickerJob?.cancel()
        startTimerIfNeeded()
    }

    /** Adds a set pre-filled with the weight and reps of the previous set. */
    fun addSet(exerciseId: String) {
        updateExercise(exerciseId) { exercise ->
            val previous = exercise.sets.lastOrNull()
            val newSet = SetInput(
                id = nextSetId++,
                weightText = previous?.weightText.orEmpty(),
                repsText = previous?.repsText.orEmpty()
            )
            exercise.copy(sets = exercise.sets + newSet)
        }
    }

    fun removeSet(exerciseId: String, setId: Long) {
        updateExercise(exerciseId) { exercise ->
            exercise.copy(sets = exercise.sets.filterNot { it.id == setId })
        }
    }

    fun updateWeight(exerciseId: String, setId: Long, input: String) {
        updateSet(exerciseId, setId) { it.copy(weightText = sanitizeWeightInput(input)) }
    }

    fun updateReps(exerciseId: String, setId: Long, input: String) {
        updateSet(exerciseId, setId) { it.copy(repsText = sanitizeRepsInput(input)) }
    }

    /** Marks a set as done or not done. Rest timer on completion is added in LOG-02. */
    fun toggleSetCompleted(exerciseId: String, setId: Long, isCompleted: Boolean) {
        updateSet(exerciseId, setId) { it.copy(isCompleted = isCompleted) }
    }

    private fun updateExercise(exerciseId: String, transform: (LoggedExercise) -> LoggedExercise) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
                    if (exercise.exerciseId == exerciseId) transform(exercise) else exercise
                }
            )
        }
    }

    private fun updateSet(exerciseId: String, setId: Long, transform: (SetInput) -> SetInput) {
        updateExercise(exerciseId) { exercise ->
            exercise.copy(sets = exercise.sets.map { set -> if (set.id == setId) transform(set) else set })
        }
    }

    // endregion

    // region Elapsed timer

    /**
     * Elapsed time is derived from [ActiveWorkoutUiState.startTimeMillis] instead of counting ticks,
     * so it stays accurate even if a tick is delayed.
     */
    private fun startTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        val start = _uiState.value.startTimeMillis ?: return
        timerJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = ((clock() - start) / 1_000L).coerceAtLeast(0L)
                _uiState.update { it.copy(elapsedSeconds = elapsed) }
                delay(TICK_MILLIS)
            }
        }
    }

    // endregion

    companion object {
        /** Manual DI (Lesson 8): pulls the repository from [FitLogApplication.container]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                ActiveWorkoutViewModel(application.container.exerciseRepository)
            }
        }
    }
}

private fun List<Exercise>.filterByName(query: String): List<Exercise> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return this
    return filter { it.name.contains(keyword, ignoreCase = true) }
}
