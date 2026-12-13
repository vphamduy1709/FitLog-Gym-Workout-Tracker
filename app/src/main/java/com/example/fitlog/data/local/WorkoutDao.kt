package com.example.fitlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.fitlog.data.local.entity.SessionWithSetsEntity
import com.example.fitlog.data.local.entity.WorkoutSessionEntity
import com.example.fitlog.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for workout sessions and sets (Lesson 9 - Room `@Dao`).
 * Read queries return [Flow] so the UI updates automatically when the tables change.
 */
@Dao
abstract class WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertSets(sets: List<WorkoutSetEntity>)

    /**
     * Inserts a session and all of its sets atomically:
     * if inserting any set fails, the session is rolled back too.
     *
     * @return the generated id of the new session.
     */
    @Transaction
    open suspend fun insertSessionWithSets(
        session: WorkoutSessionEntity,
        sets: List<WorkoutSetEntity>
    ): Long {
        val sessionId = insertSession(session.copy(sessionId = 0L))
        insertSets(sets.map { it.copy(setId = 0L, sessionId = sessionId) })
        return sessionId
    }

    @Query("SELECT * FROM workout_sessions ORDER BY startTimeMillis DESC")
    abstract fun getAllSessions(): Flow<List<WorkoutSessionEntity>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY startTimeMillis DESC")
    abstract fun getAllSessionsWithSets(): Flow<List<SessionWithSetsEntity>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE sessionId = :sessionId")
    abstract fun getSessionWithSets(sessionId: Long): Flow<SessionWithSetsEntity?>

    @Query("DELETE FROM workout_sessions WHERE sessionId = :sessionId")
    abstract suspend fun deleteSessionById(sessionId: Long)
}
