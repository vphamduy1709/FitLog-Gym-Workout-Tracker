package com.example.fitlog.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit Tests (TEST-01, mô hình AAA - Lesson 5) cho logic tính toán Volume và 1RM.
 */
class WorkoutModelsTest {

    @Test
    fun calculateSessionVolume_completedSetsOnly_sumsWeightTimesReps() {
        // Arrange
        val sets = listOf(
            WorkoutSet(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                setNumber = 1,
                weightKg = 60.0,
                reps = 10,
                isCompleted = true
            ),
            WorkoutSet(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                setNumber = 2,
                weightKg = 62.5,
                reps = 8,
                isCompleted = true
            ),
            WorkoutSet(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                setNumber = 3,
                weightKg = 100.0,
                reps = 5,
                isCompleted = false
            ),
            WorkoutSet(
                exerciseId = "plank",
                exerciseName = "Plank",
                setNumber = 1,
                weightKg = 0.0,
                reps = 1,
                isCompleted = true
            )
        )

        // Act
        val totalVolume = sets.calculateSessionVolume()

        // Assert
        assertEquals(1_100.0, totalVolume, 0.001)
    }

    @Test
    fun calculateSessionVolume_emptyOrNoCompletedSets_returnsZero() {
        // Arrange
        val uncompletedOnly = listOf(
            WorkoutSet(
                exerciseId = "squat",
                exerciseName = "Squat",
                setNumber = 1,
                weightKg = 80.0,
                reps = 8,
                isCompleted = false
            )
        )

        // Act
        val emptyVolume = emptyList<WorkoutSet>().calculateSessionVolume()
        val uncompletedVolume = uncompletedOnly.calculateSessionVolume()

        // Assert
        assertEquals(0.0, emptyVolume, 0.001)
        assertEquals(0.0, uncompletedVolume, 0.001)
    }

    @Test
    fun estimateOneRepMax_validWeightAndReps_returnsEpleyEstimate() {
        // Arrange & Act
        val oneRep = estimateOneRepMax(weightKg = 100.0, reps = 1)
        val tenReps = estimateOneRepMax(weightKg = 60.0, reps = 10)
        val fiveReps = estimateOneRepMax(weightKg = 80.0, reps = 5)

        // Assert
        assertEquals(100.0, oneRep, 0.001)
        assertEquals(80.0, tenReps, 0.001)
        assertEquals(93.3, fiveReps, 0.001)
    }

    @Test
    fun estimateOneRepMax_zeroOrNegativeInputs_returnsZero() {
        // Arrange & Act
        val zeroWeight = estimateOneRepMax(weightKg = 0.0, reps = 8)
        val negativeWeight = estimateOneRepMax(weightKg = -40.0, reps = 5)
        val zeroReps = estimateOneRepMax(weightKg = 60.0, reps = 0)
        val negativeReps = estimateOneRepMax(weightKg = 60.0, reps = -2)

        // Assert
        assertEquals(0.0, zeroWeight, 0.001)
        assertEquals(0.0, negativeWeight, 0.001)
        assertEquals(0.0, zeroReps, 0.001)
        assertEquals(0.0, negativeReps, 0.001)
    }
}
