package com.example.fitlog.data.repository

import com.example.fitlog.data.local.WorkoutDao
import com.example.fitlog.data.local.toDomain
import com.example.fitlog.data.local.toEntity
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed [WorkoutRepository] (Lesson 9).
 * Room runs suspend queries off the main thread and re-emits Flows when the tables change.
 */
class OfflineWorkoutRepository(
    private val workoutDao: WorkoutDao
) : WorkoutRepository {

    override fun getAllSessionsStream(): Flow<List<WorkoutSession>> =
        workoutDao.getAllSessions().map { entities -> entities.map { it.toDomain() } }

    override fun getAllSessionsWithSetsStream(): Flow<List<WorkoutSessionWithSets>> =
        workoutDao.getAllSessionsWithSets().map { entities -> entities.map { it.toDomain() } }

    override fun getSessionWithSetsStream(sessionId: Long): Flow<WorkoutSessionWithSets?> =
        workoutDao.getSessionWithSets(sessionId).map { it?.toDomain() }

    override suspend fun saveWorkoutSession(session: WorkoutSession, sets: List<WorkoutSet>): Long =
        workoutDao.insertSessionWithSets(
            session = session.toEntity(),
            sets = sets.map { it.toEntity() }
        )

    override suspend fun deleteSession(sessionId: Long) {
        workoutDao.deleteSessionById(sessionId)
    }
}
