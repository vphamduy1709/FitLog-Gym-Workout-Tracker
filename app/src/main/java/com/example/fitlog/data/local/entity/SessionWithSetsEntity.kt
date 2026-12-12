package com.example.fitlog.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * One-to-many relation: a session together with all of its sets.
 * Must be queried inside a `@Transaction`.
 */
data class SessionWithSetsEntity(
    @Embedded
    val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetEntity>
)
