package com.example.fitlog.data.model

import com.example.fitlog.ui.logger.SetInput
import com.example.fitlog.ui.logger.components.findCurrentBestCompletedWeightKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit Tests theo mô hình AAA (Arrange – Act – Assert, Lesson 5) cho OPT-01, OPT-02 và OPT-03 ở tầng Model.
 */
class OptionalFeaturesModelTest {

    @Test
    fun calculatePersonalRecords_picksHeaviestCompletedWeightAndTieBreaksByReps() {
        // Arrange
        val session1 = WorkoutSessionWithSets(
            session = WorkoutSession(1L, "Push 1", 1_000L, 1_800L, 1_000.0),
            sets = listOf(
                WorkoutSet(1L, 1L, "bench_press", "Bench Press", 1, 60.0, 8, isCompleted = true),
                WorkoutSet(2L, 1L, "bench_press", "Bench Press", 2, 70.0, 5, isCompleted = true),
                // Hiệp nặng hơn nhưng chưa tick hoàn thành -> không tính PR
                WorkoutSet(3L, 1L, "bench_press", "Bench Press", 3, 90.0, 3, isCompleted = false),
                // Bài bodyweight (0 kg) -> không tính PR mức tạ
                WorkoutSet(4L, 1L, "push_up", "Push Up", 1, 0.0, 25, isCompleted = true)
            )
        )
        val session2 = WorkoutSessionWithSets(
            session = WorkoutSession(2L, "Push 2", 2_000L, 1_800L, 1_200.0),
            sets = listOf(
                // Cùng mức tạ 70 kg nhưng nhiều reps hơn (8 > 5) -> phải được chọn làm PR
                WorkoutSet(5L, 2L, "bench_press", "Bench Press", 1, 70.0, 8, isCompleted = true),
                WorkoutSet(6L, 2L, "overhead_press", "Overhead Press", 1, 45.0, 6, isCompleted = true)
            )
        )

        // Act
        val records = listOf(session1, session2).calculatePersonalRecords()

        // Assert
        assertEquals(2, records.size)
        val benchPr = records["bench_press"]!!
        assertEquals(70.0, benchPr.maxWeightKg, 0.001)
        assertEquals(8, benchPr.repsAtMaxWeight)
        assertEquals(estimateOneRepMax(70.0, 8), benchPr.estimatedOneRepMaxKg, 0.001)

        val ohpPr = records["overhead_press"]!!
        assertEquals(45.0, ohpPr.maxWeightKg, 0.001)
        assertEquals(6, ohpPr.repsAtMaxWeight)
        assertNull(records["push_up"])
    }

    @Test
    fun findCurrentBestCompletedWeightKg_onlyConsidersCompletedSetsWithPositiveReps() {
        // Arrange
        val sets = listOf(
            SetInput(id = 1L, weightText = "60", repsText = "10", isCompleted = true),
            SetInput(id = 2L, weightText = "80", repsText = "5", isCompleted = false),
            SetInput(id = 3L, weightText = "70", repsText = "0", isCompleted = true),
            SetInput(id = 4L, weightText = "65", repsText = "6", isCompleted = true)
        )

        // Act
        val bestWeight = findCurrentBestCompletedWeightKg(sets)

        // Assert
        assertEquals(65.0, bestWeight ?: 0.0, 0.001)
    }

    @Test
    fun encodeAndDecodeCustomRoutinesJson_roundTripsAndHandlesInvalidJson() {
        // Arrange
        val routines = listOf(
            CustomRoutine(
                id = "custom_100",
                title = "Ngực & Tay",
                subtitle = "Ngực - Tay",
                exerciseIds = listOf("bench_press", "bicep_curl"),
                exerciseNames = listOf("Bench Press", "Bicep Curl")
            )
        )

        // Act
        val json = encodeCustomRoutinesJson(routines)
        val decoded = decodeCustomRoutinesJson(json)
        val fallbackOnInvalid = decodeCustomRoutinesJson("not-a-valid-json")
        val fallbackOnNull = decodeCustomRoutinesJson(null)

        // Assert
        assertEquals(routines, decoded)
        assertTrue(fallbackOnInvalid.isEmpty())
        assertTrue(fallbackOnNull.isEmpty())
    }

    @Test
    fun themeMode_fromStorageValue_parsesKnownModesAndDefaultsToSystem() {
        // Arrange & Act & Assert
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageValue("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue("SYSTEM"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorageValue("UNKNOWN_VALUE"))
    }
}
