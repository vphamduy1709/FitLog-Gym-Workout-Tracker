package com.example.fitlog.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room table storing one finished workout session (Lesson 9 - Room `@Entity`).
 */
@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Long = 0L,
    val title: String,
    val startTimeMillis: Long,
    val durationSeconds: Long,
    val totalVolumeKg: Double
)
