package com.example.fitlog.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fitlog.data.local.entity.WorkoutSessionEntity
import com.example.fitlog.data.local.entity.WorkoutSetEntity
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.data.repository.OfflineWorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutDaoTest {

    private lateinit var database: FitLogDatabase
    private lateinit var dao: WorkoutDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FitLogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.workoutDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun sessionEntity(title: String, startTimeMillis: Long) = WorkoutSessionEntity(
        title = title,
        startTimeMillis = startTimeMillis,
        durationSeconds = 1_800L,
        totalVolumeKg = 1_000.0
    )

    private fun setEntity(exerciseId: String, setNumber: Int) = WorkoutSetEntity(
        sessionId = 0L,
        exerciseId = exerciseId,
        exerciseName = exerciseId,
        setNumber = setNumber,
        weightKg = 50.0,
        reps = 10,
        isCompleted = true
    )

    @Test
    fun insertSessionWithSets_assignsGeneratedSessionIdToAllSets() = runTest {
        // Arrange
        val sets = listOf(setEntity("bench_press", 1), setEntity("bench_press", 2))

        // Act
        val sessionId = dao.insertSessionWithSets(sessionEntity("Push Day", 1_000L), sets)
        val saved = dao.getSessionWithSets(sessionId).first()

        // Assert
        assertNotNull(saved)
        assertEquals("Push Day", saved!!.session.title)
        assertEquals(2, saved.sets.size)
        assertTrue(saved.sets.all { it.sessionId == sessionId })
    }

    @Test
    fun getAllSessions_returnsNewestFirst() = runTest {
        // Arrange
        dao.insertSessionWithSets(sessionEntity("Old", 1_000L), emptyList())
        dao.insertSessionWithSets(sessionEntity("Newest", 3_000L), emptyList())
        dao.insertSessionWithSets(sessionEntity("Middle", 2_000L), emptyList())

        // Act
        val titles = dao.getAllSessions().first().map { it.title }

        // Assert
        assertEquals(listOf("Newest", "Middle", "Old"), titles)
    }

    @Test
    fun getAllSessionsWithSets_returnsNewestFirstWithTheirOwnSets() = runTest {
        // Arrange
        dao.insertSessionWithSets(
            sessionEntity("Old", 1_000L),
            listOf(setEntity("squat", 1))
        )
        dao.insertSessionWithSets(
            sessionEntity("New", 2_000L),
            listOf(setEntity("bench_press", 1), setEntity("row", 1))
        )

        // Act
        val result = dao.getAllSessionsWithSets().first()

        // Assert
        assertEquals(listOf("New", "Old"), result.map { it.session.title })
        assertEquals(listOf("bench_press", "row"), result[0].sets.map { it.exerciseId }.sorted())
        assertEquals(listOf("squat"), result[1].sets.map { it.exerciseId })
    }

    @Test
    fun deleteSessionById_cascadesDeleteToItsSets() = runTest {
        // Arrange
        val deletedId = dao.insertSessionWithSets(
            sessionEntity("Leg Day", 1_000L),
            listOf(setEntity("squat", 1), setEntity("squat", 2))
        )
        val keptId = dao.insertSessionWithSets(
            sessionEntity("Pull Day", 2_000L),
            listOf(setEntity("row", 1))
        )

        // Act
        dao.deleteSessionById(deletedId)

        // Assert
        assertNull(dao.getSessionWithSets(deletedId).first())
        assertEquals(0, countSetsOf(deletedId))
        assertEquals(1, countSetsOf(keptId))
    }

    @Test
    fun getSessionWithSets_unknownId_returnsNull() = runTest {
        // Arrange (empty database)

        // Act
        val result = dao.getSessionWithSets(999L).first()

        // Assert
        assertNull(result)
    }

    @Test
    fun repository_saveThenDelete_updatesSessionsStream() = runTest {
        // Arrange
        val repository = OfflineWorkoutRepository(dao)
        val session = WorkoutSession(
            title = "Full Body",
            startTimeMillis = 5_000L,
            durationSeconds = 2_400L,
            totalVolumeKg = 500.0
        )
        val sets = listOf(
            WorkoutSet(
                exerciseId = "squat",
                exerciseName = "Barbell Back Squat",
                setNumber = 1,
                weightKg = 50.0,
                reps = 10,
                isCompleted = true
            )
        )

        // Act
        val savedId = repository.saveWorkoutSession(session, sets)
        val afterSave = repository.getAllSessionsStream().first()
        val detail = repository.getSessionWithSetsStream(savedId).first()
        repository.deleteSession(savedId)
        val afterDelete = repository.getAllSessionsStream().first()

        // Assert
        assertEquals(listOf(savedId), afterSave.map { it.sessionId })
        assertEquals("Barbell Back Squat", detail!!.sets.single().exerciseName)
        assertTrue(afterDelete.isEmpty())
    }

    private fun countSetsOf(sessionId: Long): Int =
        database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM workout_sets WHERE sessionId = ?", arrayOf<Any>(sessionId))
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
}
