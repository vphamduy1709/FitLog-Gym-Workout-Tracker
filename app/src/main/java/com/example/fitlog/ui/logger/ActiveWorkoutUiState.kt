package com.example.fitlog.ui.logger

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.PersonalRecord

/**
 * One set row being edited. Weight and reps are kept as raw text so partially typed
 * values (e.g. "62.") are not lost; they are converted to `WorkoutSet` when saving
 * (see `toCompletedWorkoutSets`).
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
 * Countdown shown after a set is completed.
 *
 * @property totalSeconds full length of the current rest, including any `+15s`; used for progress.
 */
data class RestTimerState(
    val remainingSeconds: Int,
    val totalSeconds: Int
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds
}

/** Rest lengths the user can pick; the choice is stored in Preferences DataStore. */
val REST_DURATION_OPTIONS: List<Int> = listOf(60, 90, 120)
const val DEFAULT_REST_SECONDS: Int = 60

/**
 * Immutable UI state of the Active Workout Logger screen.
 *
 * @property workoutTitle tiêu đề buổi tập khi mở từ Preset Routine (ví dụ "Push Day"); `null` nếu là buổi tập trống.
 * @property startTimeMillis when the first exercise was added; `null` until the workout starts.
 * @property defaultRestSeconds rest length read from DataStore, used when a set is completed.
 * @property restTimer running rest countdown, or `null` when no rest is in progress.
 * @property isLoadingPreset `true` trong lúc nạp danh sách bài tập thật từ API cho Preset Routine.
 * @property presetError thông báo lỗi nếu nạp Preset Routine từ API thất bại.
 * @property isSaving `true` while the workout is being written to the repository.
 * @property finishError message shown when the workout cannot be finished or saved.
 * @property savedSessionId id of the session just saved; the screen navigates to History once
 *   and then calls `onWorkoutSavedHandled()`.
 */
data class ActiveWorkoutUiState(
    val workoutTitle: String? = null,
    val startTimeMillis: Long? = null,
    val elapsedSeconds: Long = 0L,
    val exercises: List<LoggedExercise> = emptyList(),
    val personalRecords: Map<String, PersonalRecord> = emptyMap(),
    val picker: ExercisePickerState = ExercisePickerState.Hidden,
    val defaultRestSeconds: Int = DEFAULT_REST_SECONDS,
    val restTimer: RestTimerState? = null,
    val isLoadingPreset: Boolean = false,
    val presetError: String? = null,
    val isSaving: Boolean = false,
    val finishError: String? = null,
    val savedSessionId: Long? = null
) {
    val isStarted: Boolean get() = startTimeMillis != null
}
