package com.example.fitlog.ui.history

import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Kotlin helpers of the History screens (Lesson 1–3: extension functions,
 * `groupBy`, `map`, `joinToString`). They have no Android dependency, so they are unit tested on the JVM.
 */

/** The sets of one exercise inside a saved session, in the order they were logged. */
data class ExerciseSets(
    val exerciseId: String,
    val exerciseName: String,
    val sets: List<WorkoutSet>
)

/**
 * Groups sets by exercise. `groupBy` keeps the first-seen order of the keys,
 * so exercises appear in the order the user logged them; sets are sorted by `setNumber`.
 */
fun List<WorkoutSet>.groupByExercise(): List<ExerciseSets> =
    groupBy { it.exerciseId }
        .map { (exerciseId, sets) ->
            ExerciseSets(
                exerciseId = exerciseId,
                exerciseName = sets.first().exerciseName,
                sets = sets.sortedBy { it.setNumber }
            )
        }

/** Number of different exercises in a session. */
fun List<WorkoutSet>.countExercises(): Int = map { it.exerciseId }.distinct().size

/** Date and time of a session, e.g. "12/12/2026 18:30". */
fun formatSessionDateTime(
    startTimeMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply { this.timeZone = timeZone }
    return formatter.format(Date(startTimeMillis))
}

/** Workout length for people, e.g. "45 phút", "1 giờ 5 phút" or "40 giây". */
fun formatDuration(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    return when {
        hours > 0 && minutes > 0 -> "$hours giờ $minutes phút"
        hours > 0 -> "$hours giờ"
        minutes > 0 -> "$minutes phút"
        else -> "$seconds giây"
    }
}

/** A weight without a useless ".0": 60.0 -> "60", 62.5 -> "62.5". */
fun formatKg(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.ROOT, "%.1f", value)
    }

/** One set as text: "60 kg × 10", or "Tự trọng × 10" when no weight was logged. */
fun WorkoutSet.formatWeightAndReps(): String {
    val weight = if (weightKg > 0.0) "${formatKg(weightKg)} kg" else "Tự trọng"
    return "$weight × $reps"
}

/**
 * Plain-text summary sent with `Intent.ACTION_SEND` (Messenger, Zalo, Notes...).
 */
fun WorkoutSessionWithSets.toShareText(timeZone: TimeZone = TimeZone.getDefault()): String =
    buildString {
        appendLine("FitLog - ${session.title}")
        appendLine("Ngày: ${formatSessionDateTime(session.startTimeMillis, timeZone)}")
        appendLine("Thời lượng: ${formatDuration(session.durationSeconds)}")
        append("Tổng Volume: ${formatKg(session.totalVolumeKg)} kg")
        sets.groupByExercise().forEach { exercise ->
            appendLine()
            appendLine()
            append(exercise.exerciseName)
            exercise.sets.forEach { set ->
                appendLine()
                append("  Set ${set.setNumber}: ${set.formatWeightAndReps()}")
            }
        }
    }
