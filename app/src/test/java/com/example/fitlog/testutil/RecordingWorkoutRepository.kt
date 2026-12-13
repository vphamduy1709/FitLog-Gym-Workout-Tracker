package com.example.fitlog.testutil

import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory fake [WorkoutRepository] that records every saved session.
 * Set [failure] to make the next saves throw, like a Room error would.
 */
class RecordingWorkoutRepository : WorkoutRepository {

    var failure: RuntimeException? = null
    private val saved = MutableStateFlow<List<WorkoutSessionWithSets>>(emptyList())
    val savedSessions: List<WorkoutSessionWithSets> get() = saved.value

    override fun getAllSessionsStream(): Flow<List<WorkoutSession>> =
        saved.map { list -> list.map { it.session } }

    override fun getAllSessionsWithSetsStream(): Flow<List<WorkoutSessionWithSets>> =
        saved.map { list -> list.sortedByDescending { it.session.startTimeMillis } }

    override fun getSessionWithSetsStream(sessionId: Long): Flow<WorkoutSessionWithSets?> =
        saved.map { list -> list.firstOrNull { it.session.sessionId == sessionId } }

    override suspend fun saveWorkoutSession(session: WorkoutSession, sets: List<WorkoutSet>): Long {
        failure?.let { throw it }
        val id = saved.value.size + 1L
        saved.value = saved.value + WorkoutSessionWithSets(
            session = session.copy(sessionId = id),
            sets = sets.map { it.copy(sessionId = id) }
        )
        return id
    }

    override suspend fun deleteSession(sessionId: Long) {
        saved.value = saved.value.filterNot { it.session.sessionId == sessionId }
    }
}
