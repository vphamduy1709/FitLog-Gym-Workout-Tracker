package com.example.fitlog.ui.logger

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup

/**
 * One set row being edited. Weight and reps are kept as raw text so partially typed
 * values (e.g. "62.") are not lost; they are converted to `WorkoutSet` when saving (LOG-02).
 *
 * @property id stable local key used by Compose lists and events (not the Room id).
 */
data class SetInput(
    val id: Long,
    val weightText: String = "",
    val repsText: String = "",
    val isCompleted: Boolean = false
)

/** An exercise added to the current workout together with its sets. */
data class LoggedExercise(
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val sets: List<SetInput>
)

/** State of the "add exercise" bottom sheet. */
sealed interface ExercisePickerState {
    data object Hidden : ExercisePickerState
    data object Loading : ExercisePickerState
    data class Success(
        val query: String,
        val results: List<Exercise>
    ) : ExercisePickerState

    data class Error(val message: String) : ExercisePickerState
}

/**
 * Immutable UI state of the Active Workout Logger screen.
 *
 * @property startTimeMillis when the first exercise was added; `null` until the workout starts.
 */
data class ActiveWorkoutUiState(
    val startTimeMillis: Long? = null,
    val elapsedSeconds: Long = 0L,
    val exercises: List<LoggedExercise> = emptyList(),
    val picker: ExercisePickerState = ExercisePickerState.Hidden
) {
    val isStarted: Boolean get() = startTimeMillis != null
}
