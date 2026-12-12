package com.example.fitlog.ui.logger

import com.example.fitlog.data.model.WorkoutSet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Converts the in-progress workout into the sets that will be saved (Lesson 1–3: `flatMap`,
 * `filter`, `mapIndexed`).
 *
 * Rules:
 * - only sets that are ticked as completed and have `reps > 0` are kept;
 * - an empty weight is saved as `0.0` kg (bodyweight exercises);
 * - `setNumber` is renumbered from 1 inside each exercise, so removed or skipped sets leave no gaps.
 */
fun List<LoggedExercise>.toCompletedWorkoutSets(): List<WorkoutSet> =
    flatMap { exercise ->
        exercise.sets
            .filter { it.isValidCompletedSet() }
            .mapIndexed { index, set ->
                WorkoutSet(
                    exerciseId = exercise.exerciseId,
                    exerciseName = exercise.exerciseName,
                    setNumber = index + 1,
                    weightKg = set.weightText.toDoubleOrNull() ?: 0.0,
                    reps = set.repsText.toInt(),
                    isCompleted = true
                )
            }
    }

/** A set counts towards the saved workout only when it is ticked and has at least one rep. */
fun SetInput.isValidCompletedSet(): Boolean =
    isCompleted && (repsText.toIntOrNull() ?: 0) > 0

/**
 * Default title of a workout started from the empty logger, e.g. "Buổi tập 12/12/2026".
 * Preset routines (INT-01) will pass their own title instead.
 */
fun defaultWorkoutTitle(
    startTimeMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { this.timeZone = timeZone }
    return "Buổi tập ${formatter.format(Date(startTimeMillis))}"
}
