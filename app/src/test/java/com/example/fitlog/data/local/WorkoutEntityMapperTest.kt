package com.example.fitlog.data.local

import com.example.fitlog.data.local.entity.SessionWithSetsEntity
import com.example.fitlog.data.local.entity.WorkoutSessionEntity
import com.example.fitlog.data.local.entity.WorkoutSetEntity
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutEntityMapperTest {

    private val session = WorkoutSession(
        sessionId = 7L,
        title = "Push Day",
        startTimeMillis = 1_700_000_000_000L,
        durationSeconds = 3_600L,
        totalVolumeKg = 1_250.5
    )

    private val set = WorkoutSet(
        setId = 3L,
        sessionId = 7L,
        exerciseId = "bench_press",
        exerciseName = "Barbell Bench Press",
        setNumber = 2,
        weightKg = 62.5,
        reps = 8,
        isCompleted = true
    )

    @Test
    fun session_toEntityThenToDomain_keepsAllFields() {
        // Arrange (session above)

        // Act
        val roundTrip = session.toEntity().toDomain()

        // Assert
        assertEquals(session, roundTrip)
    }

    @Test
    fun set_toEntityThenToDomain_keepsAllFields() {
        // Arrange (set above)

        // Act
        val roundTrip = set.toEntity().toDomain()

        // Assert
        assertEquals(set, roundTrip)
    }

    @Test
    fun sessionWithSets_toDomain_sortsSetsByInsertionOrder() {
        // Arrange
        val entity = SessionWithSetsEntity(
            session = WorkoutSessionEntity(7L, "Push Day", 0L, 60L, 0.0),
            sets = listOf(
                WorkoutSetEntity(12L, 7L, "ohp", "Overhead Press", 1, 40.0, 10, true),
                WorkoutSetEntity(10L, 7L, "bench_press", "Barbell Bench Press", 1, 60.0, 10, true),
                WorkoutSetEntity(11L, 7L, "bench_press", "Barbell Bench Press", 2, 60.0, 8, false)
            )
        )

        // Act
        val domain = entity.toDomain()

        // Assert
        assertEquals(7L, domain.session.sessionId)
        assertEquals(listOf(10L, 11L, 12L), domain.sets.map { it.setId })
    }
}
