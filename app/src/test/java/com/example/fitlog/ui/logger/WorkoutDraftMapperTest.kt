package com.example.fitlog.ui.logger

import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class WorkoutDraftMapperTest {

    @Test
    fun toCompletedWorkoutSets_mixedSets_keepsOnlyCompletedWithRepsAndRenumbers() {
        // Arrange
        val draft = listOf(
            LoggedExercise(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                muscleGroup = MuscleGroup.CHEST,
                sets = listOf(
                    SetInput(1L, "60", "10", isCompleted = true),
                    SetInput(2L, "60", "8", isCompleted = false),
                    SetInput(3L, "62.5", "6", isCompleted = true),
                    SetInput(4L, "60", "", isCompleted = true)
                )
            ),
            LoggedExercise(
                exerciseId = "pull_up",
                exerciseName = "Pull Up",
                muscleGroup = MuscleGroup.BACK,
                sets = listOf(SetInput(5L, "", "12", isCompleted = true))
            )
        )

        // Act
        val sets = draft.toCompletedWorkoutSets()

        // Assert
        assertEquals(
            listOf(
                WorkoutSet(0L, 0L, "bench_press", "Barbell Bench Press", 1, 60.0, 10, true),
                WorkoutSet(0L, 0L, "bench_press", "Barbell Bench Press", 2, 62.5, 6, true),
                WorkoutSet(0L, 0L, "pull_up", "Pull Up", 1, 0.0, 12, true)
            ),
            sets
        )
    }

    @Test
    fun toCompletedWorkoutSets_noCompletedSets_returnsEmptyList() {
        // Arrange
        val draft = listOf(
            LoggedExercise(
                exerciseId = "squat",
                exerciseName = "Squat",
                muscleGroup = MuscleGroup.LEGS,
                sets = listOf(SetInput(1L, "80", "8"), SetInput(2L, "80", "0", isCompleted = true))
            )
        )

        // Act
        val sets = draft.toCompletedWorkoutSets()

        // Assert
        assertTrue(sets.isEmpty())
    }

    @Test
    fun defaultWorkoutTitle_utcTimestamp_formatsDayMonthYear() {
        // Arrange
        val startMillis = 1_797_033_600_000L // 2026-12-12T00:00:00Z

        // Act
        val title = defaultWorkoutTitle(startMillis, TimeZone.getTimeZone("UTC"))

        // Assert
        assertEquals("Buổi tập 12/12/2026", title)
    }
}
