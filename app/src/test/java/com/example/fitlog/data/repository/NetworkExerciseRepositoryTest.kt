package com.example.fitlog.data.repository

import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.network.ExerciseApiService
import com.example.fitlog.data.network.ExerciseDto
import com.squareup.moshi.JsonDataException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkExerciseRepositoryTest {

    private class FakeExerciseApiService(
        var responseProvider: suspend () -> List<ExerciseDto>
    ) : ExerciseApiService {
        var callCount: Int = 0
            private set

        override suspend fun getExercises(): List<ExerciseDto> {
            callCount++
            return responseProvider()
        }
    }

    private val sampleDtos = listOf(
        ExerciseDto(
            id = "bench_press",
            name = "Barbell Bench Press",
            equipment = "barbell",
            primaryMuscles = listOf("chest"),
            instructions = listOf("Press the bar upward."),
            images = listOf("bench_press/0.jpg")
        ),
        ExerciseDto(
            id = "back_squat",
            name = "Barbell Back Squat",
            equipment = "barbell",
            primaryMuscles = listOf("quadriceps"),
            instructions = listOf("Squat down and stand back up."),
            images = listOf("back_squat/0.jpg")
        ),
        // Invalid DTO missing name should be filtered out safely
        ExerciseDto(id = "invalid_entry", name = null)
    )

    @Test
    fun getExercises_calledTwice_usesRamCacheAndCallsApiOnce() = runTest {
        // Arrange
        val fakeApi = FakeExerciseApiService { sampleDtos }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act
        val firstResult = repository.getExercises()
        val secondResult = repository.getExercises()

        // Assert
        assertEquals(1, fakeApi.callCount)
        assertEquals(2, firstResult.size)
        assertEquals(firstResult, secondResult)
        assertEquals(MuscleGroup.CHEST, firstResult[0].muscleGroup)
    }

    @Test
    fun getExercises_concurrentCalls_coalesceIntoSingleNetworkRequest() = runTest {
        // Arrange
        val fakeApi = FakeExerciseApiService {
            delay(200)
            sampleDtos
        }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act
        val results = List(5) {
            async { repository.getExercises() }
        }.awaitAll()

        // Assert
        assertEquals(1, fakeApi.callCount)
        results.forEach { list ->
            assertEquals(2, list.size)
        }
    }

    @Test
    fun getExerciseById_afterLoad_returnsItemFromCacheWithoutExtraNetworkCall() = runTest {
        // Arrange
        val fakeApi = FakeExerciseApiService { sampleDtos }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act
        val found = repository.getExerciseById("back_squat")
        val missing = repository.getExerciseById("non_existent")

        // Assert
        assertEquals(1, fakeApi.callCount)
        assertEquals("Barbell Back Squat", found?.name)
        assertEquals(MuscleGroup.LEGS, found?.muscleGroup)
        assertNull(missing)
    }

    @Test
    fun getExercises_ioException_throwsExerciseFetchExceptionAndAllowsRetry() = runTest {
        // Arrange
        var shouldFail = true
        val fakeApi = FakeExerciseApiService {
            if (shouldFail) throw IOException("No internet connection")
            sampleDtos
        }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act & Assert: first call fails without polluting cache
        try {
            repository.getExercises()
            fail("Expected ExerciseFetchException")
        } catch (e: IOException) {
            assertTrue(e is ExerciseFetchException)
            assertTrue(e.cause is IOException)
        }

        // Act & Assert: retry succeeds once network is back
        shouldFail = false
        val recovered = repository.getExercises()
        assertEquals(2, fakeApi.callCount)
        assertEquals(2, recovered.size)
    }

    @Test
    fun getExercises_httpException_throwsExerciseFetchException() = runTest {
        // Arrange
        val errorResponse = Response.error<List<ExerciseDto>>(
            503,
            "Service Unavailable".toResponseBody("text/plain".toMediaType())
        )
        val fakeApi = FakeExerciseApiService { throw HttpException(errorResponse) }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act & Assert
        try {
            repository.getExercises()
            fail("Expected ExerciseFetchException")
        } catch (e: ExerciseFetchException) {
            assertTrue(e.message.orEmpty().contains("503"))
            assertTrue(e.cause is HttpException)
        }
    }

    @Test
    fun getExercises_jsonDataException_throwsExerciseFetchException() = runTest {
        // Arrange
        val fakeApi = FakeExerciseApiService { throw JsonDataException("Malformed JSON") }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act & Assert
        try {
            repository.getExercises()
            fail("Expected ExerciseFetchException")
        } catch (e: ExerciseFetchException) {
            assertTrue(e.cause is JsonDataException)
        }
    }

    @Test
    fun getExercises_cancellationException_isNotSwallowed() = runTest {
        // Arrange
        val fakeApi = FakeExerciseApiService { throw CancellationException("Cancelled by caller") }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        // Act & Assert
        try {
            repository.getExercises()
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // Expected
        }
    }

    @Test
    fun refreshExercises_failurePreservesPreviousCache() = runTest {
        // Arrange
        var failNext = false
        val fakeApi = FakeExerciseApiService {
            if (failNext) throw IOException("Temporary timeout")
            sampleDtos
        }
        val repository = NetworkExerciseRepository(
            apiService = fakeApi,
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )

        val initial = repository.getExercises()
        assertEquals(2, initial.size)

        // Act: refresh fails
        failNext = true
        try {
            repository.refreshExercises()
            fail("Expected ExerciseFetchException")
        } catch (_: ExerciseFetchException) {
            // Expected
        }

        // Assert: previous cache is still intact without another network call
        val afterFailedRefresh = repository.getExercises()
        assertEquals(2, fakeApi.callCount)
        assertEquals(initial, afterFailedRefresh)
    }
}
