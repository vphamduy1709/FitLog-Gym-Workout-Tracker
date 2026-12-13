package com.example.fitlog.data.repository

import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.WorkoutSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

interface WorkoutRepository {
    fun getAllSessionsStream(): Flow<List<WorkoutSession>>

    /** Every session with its sets, newest first (History cards & Home stats need the sets too). */
    fun getAllSessionsWithSetsStream(): Flow<List<WorkoutSessionWithSets>>
    fun getSessionWithSetsStream(sessionId: Long): Flow<WorkoutSessionWithSets?>
    suspend fun saveWorkoutSession(session: WorkoutSession, sets: List<WorkoutSet>): Long
    suspend fun deleteSession(sessionId: Long)
}

/**
 * In-memory fake repository used during parallel development (Sprint 1)
 * so Home Dashboard (Dev A) can observe live Flow stats before Room DB (Dev B) is merged.
 */
class FakeWorkoutRepository : WorkoutRepository {
    private var nextSessionId = 2L
    private val sessionsFlow = MutableStateFlow(
        listOf(
            WorkoutSessionWithSets(
                session = WorkoutSession(
                    sessionId = 1L,
                    title = "Push Day (Sample)",
                    startTimeMillis = System.currentTimeMillis() - 86_400_000L,
                    durationSeconds = 2700L,
                    totalVolumeKg = 2400.0
                ),
                sets = listOf(
                    WorkoutSet(1L, 1L, "bench_press", "Barbell Bench Press", 1, 60.0, 10, true),
                    WorkoutSet(2L, 1L, "bench_press", "Barbell Bench Press", 2, 60.0, 10, true),
                    WorkoutSet(3L, 1L, "overhead_press", "Overhead Press", 1, 40.0, 10, true),
                    WorkoutSet(4L, 1L, "overhead_press", "Overhead Press", 2, 40.0, 10, true),
                    WorkoutSet(5L, 1L, "incline_dumbbell_press", "Incline Dumbbell Press", 1, 20.0, 20, true)
                )
            )
        )
    )

    override fun getAllSessionsStream(): Flow<List<WorkoutSession>> =
        sessionsFlow.map { list -> list.map { it.session }.sortedByDescending { it.startTimeMillis } }

    override fun getAllSessionsWithSetsStream(): Flow<List<WorkoutSessionWithSets>> =
        sessionsFlow.map { list -> list.sortedByDescending { it.session.startTimeMillis } }

    override fun getSessionWithSetsStream(sessionId: Long): Flow<WorkoutSessionWithSets?> =
        sessionsFlow.map { list -> list.firstOrNull { it.session.sessionId == sessionId } }

    override suspend fun saveWorkoutSession(session: WorkoutSession, sets: List<WorkoutSet>): Long {
        val assignedId = nextSessionId++
        val savedSession = session.copy(sessionId = assignedId)
        val savedSets = sets.mapIndexed { idx, set ->
            set.copy(setId = assignedId * 100 + idx, sessionId = assignedId)
        }
        sessionsFlow.update { current ->
            listOf(WorkoutSessionWithSets(savedSession, savedSets)) + current
        }
        return assignedId
    }

    override suspend fun deleteSession(sessionId: Long) {
        sessionsFlow.update { current -> current.filterNot { it.session.sessionId == sessionId } }
    }
}
