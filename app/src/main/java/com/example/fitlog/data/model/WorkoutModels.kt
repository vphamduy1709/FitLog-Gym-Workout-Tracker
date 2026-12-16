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

/**
 * Kỷ lục cá nhân (PR - Personal Record) của một bài tập (OPT-01):
 * lưu mức tạ nặng nhất từng hoàn thành (weightKg > 0, reps > 0),
 * số reps ở mức tạ đó và mức 1RM ước tính.
 */
data class PersonalRecord(
    val exerciseId: String,
    val exerciseName: String,
    val maxWeightKg: Double,
    val repsAtMaxWeight: Int,
    val estimatedOneRepMaxKg: Double
)

/**
 * Tính kỷ lục cá nhân (mức tạ nặng nhất từng nâng) cho từng bài tập
 * từ danh sách các buổi tập đã lưu (OPT-01 — Lesson 1–3: `flatMap`, `filter`, `groupBy`).
 * Nếu nhiều hiệp có cùng mức tạ nặng nhất, ưu tiên hiệp có số reps cao hơn.
 */
fun List<WorkoutSessionWithSets>.calculatePersonalRecords(): Map<String, PersonalRecord> {
    val completedWeightedSets = flatMap { it.sets }
        .filter { set -> set.isCompleted && set.weightKg > 0.0 && set.reps > 0 }

    val setsByExercise = completedWeightedSets.groupBy { it.exerciseId }
    val records = mutableMapOf<String, PersonalRecord>()

    for ((exerciseId, exerciseSets) in setsByExercise) {
        var bestSet = exerciseSets.first()
        for (set in exerciseSets) {
            val isHeavier = set.weightKg > bestSet.weightKg
            val isSameWeightMoreReps = set.weightKg == bestSet.weightKg && set.reps > bestSet.reps
            if (isHeavier || isSameWeightMoreReps) {
                bestSet = set
            }
        }
        records[exerciseId] = PersonalRecord(
            exerciseId = exerciseId,
            exerciseName = bestSet.exerciseName,
            maxWeightKg = bestSet.weightKg,
            repsAtMaxWeight = bestSet.reps,
            estimatedOneRepMaxKg = estimateOneRepMax(bestSet.weightKg, bestSet.reps)
        )
    }

    return records
}
