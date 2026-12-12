package com.example.fitlog.data.local

import com.example.fitlog.data.local.entity.SessionWithSetsEntity
import com.example.fitlog.data.local.entity.WorkoutSessionEntity
import com.example.fitlog.data.local.entity.WorkoutSetEntity
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet

/**
 * Extension functions (Lesson 1–3) mapping between Room entities and domain models,
 * so the shared contract in `data/model` stays free of Room annotations.
 */

fun WorkoutSession.toEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
    sessionId = sessionId,
    title = title,
    startTimeMillis = startTimeMillis,
    durationSeconds = durationSeconds,
    totalVolumeKg = totalVolumeKg
)

fun WorkoutSessionEntity.toDomain(): WorkoutSession = WorkoutSession(
    sessionId = sessionId,
    title = title,
    startTimeMillis = startTimeMillis,
    durationSeconds = durationSeconds,
    totalVolumeKg = totalVolumeKg
)

fun WorkoutSet.toEntity(): WorkoutSetEntity = WorkoutSetEntity(
    setId = setId,
    sessionId = sessionId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    isCompleted = isCompleted
)

fun WorkoutSetEntity.toDomain(): WorkoutSet = WorkoutSet(
    setId = setId,
    sessionId = sessionId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    setNumber = setNumber,
    weightKg = weightKg,
    reps = reps,
    isCompleted = isCompleted
)

/**
 * Sets are returned in insertion order (ascending `setId`), which keeps
 * exercises and sets in the same order the user logged them.
 */
fun SessionWithSetsEntity.toDomain(): WorkoutSessionWithSets = WorkoutSessionWithSets(
    session = session.toDomain(),
    sets = sets.sortedBy { it.setId }.map { it.toDomain() }
)
