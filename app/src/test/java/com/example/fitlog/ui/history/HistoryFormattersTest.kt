package com.example.fitlog.ui.history

import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class HistoryFormattersTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun set(exerciseId: String, name: String, setNumber: Int, weightKg: Double, reps: Int) =
        WorkoutSet(
            exerciseId = exerciseId,
            exerciseName = name,
            setNumber = setNumber,
            weightKg = weightKg,
            reps = reps,
            isCompleted = true
        )

    @Test
    fun groupByExercise_mixedSets_keepsLoggedExerciseOrderAndSortsSets() {
        // Arrange
        val sets = listOf(
            set("bench_press", "Barbell Bench Press", 2, 60.0, 8),
            set("push_up", "Push Up", 1, 0.0, 20),
            set("bench_press", "Barbell Bench Press", 1, 60.0, 10)
        )

        // Act
        val grouped = sets.groupByExercise()

        // Assert
        assertEquals(listOf("bench_press", "push_up"), grouped.map { it.exerciseId })
        assertEquals(listOf(1, 2), grouped[0].sets.map { it.setNumber })
        assertEquals("Push Up", grouped[1].exerciseName)
    }

    @Test
    fun countExercises_repeatedExercise_countsItOnce() {
        // Arrange
        val sets = listOf(
            set("squat", "Squat", 1, 80.0, 5),
            set("squat", "Squat", 2, 80.0, 5),
            set("row", "Row", 1, 50.0, 10)
        )

        // Act
        val count = sets.countExercises()

        // Assert
        assertEquals(2, count)
    }

    @Test
    fun formatDuration_variousLengths_usesHoursMinutesOrSeconds() {
        // Arrange
        val inputs = listOf(40L, 2_700L, 3_600L, 3_900L, -5L)

        // Act
        val texts = inputs.map { formatDuration(it) }

        // Assert
        assertEquals(listOf("40 giây", "45 phút", "1 giờ", "1 giờ 5 phút", "0 giây"), texts)
    }

    @Test
    fun formatKg_wholeAndDecimalValues_dropsUselessDecimal() {
        // Arrange
        val values = listOf(60.0, 62.5, 0.0)

        // Act
        val texts = values.map { formatKg(it) }

        // Assert
        assertEquals(listOf("60", "62.5", "0"), texts)
    }

    @Test
    fun toShareText_sessionWithSets_listsSummaryThenEveryExerciseAndSet() {
        // Arrange
        val session = WorkoutSessionWithSets(
            session = WorkoutSession(
                sessionId = 1L,
                title = "Push Day",
                startTimeMillis = 0L,
                durationSeconds = 2_700L,
                totalVolumeKg = 600.0
            ),
            sets = listOf(
                set("bench_press", "Barbell Bench Press", 1, 60.0, 10),
                set("push_up", "Push Up", 1, 0.0, 20)
            )
        )

        // Act
        val text = session.toShareText(utc)

        // Assert
        val expected = """
            FitLog - Push Day
            Ngày: 01/01/1970 00:00
            Thời lượng: 45 phút
            Tổng Volume: 600 kg

            Barbell Bench Press
              Set 1: 60 kg × 10

            Push Up
              Set 1: Tự trọng × 20
        """.trimIndent()
        assertEquals(expected, text)
    }
}
