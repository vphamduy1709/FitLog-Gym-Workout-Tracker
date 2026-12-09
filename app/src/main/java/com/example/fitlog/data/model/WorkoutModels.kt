package com.example.fitlog.data.model

import kotlin.math.roundToInt

data class WorkoutSession(
    val sessionId: Long = 0L,
    val title: String,
    val startTimeMillis: Long,
    val durationSeconds: Long,
    val totalVolumeKg: Double
)

data class WorkoutSet(
    val setId: Long = 0L,
    val sessionId: Long = 0L,
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean = false
)

data class WorkoutSessionWithSets(
    val session: WorkoutSession,
    val sets: List<WorkoutSet>
)

/**
 * Extension function (Lesson 1–3) calculating total completed volume in kg.
 */
fun List<WorkoutSet>.calculateSessionVolume(): Double =
    filter { it.isCompleted && it.weightKg > 0.0 && it.reps > 0 }
        .sumOf { it.weightKg * it.reps }

/**
 * Epley formula for estimating 1-Rep Max (1RM) in kg.
 */
fun estimateOneRepMax(weightKg: Double, reps: Int): Double {
    if (weightKg <= 0.0 || reps <= 0) return 0.0
    if (reps == 1) return weightKg
    return ((weightKg * (1.0 + reps / 30.0)) * 10.0).roundToInt() / 10.0
}
