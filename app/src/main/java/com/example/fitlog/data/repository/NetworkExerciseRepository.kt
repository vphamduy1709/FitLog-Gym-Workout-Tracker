package com.example.fitlog.data.repository

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.network.ExerciseApiService
import com.example.fitlog.data.network.toExercise
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * Thrown when fetching or parsing exercises from the remote API fails.
 * Extends [IOException] so UI/ViewModel layers catching standard network IO exceptions handle it uniformly.
 */
class ExerciseFetchException(
    message: String,
    cause: Throwable? = null
) : IOException(message, cause)

/**
 * Network-backed [ExerciseRepository] using Retrofit + Moshi (`free-exercise-db`)
 * with an atomic in-memory RAM cache guarded by a Coroutine [Mutex].
 */
class NetworkExerciseRepository(
    private val apiService: ExerciseApiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ExerciseRepository {

    private data class ExerciseCache(
        val list: List<Exercise>,
        val byId: Map<String, Exercise>
    )

    private val cacheMutex = Mutex()

    @Volatile
    private var cache: ExerciseCache? = null

    override suspend fun getExercises(): List<Exercise> {
        cache?.let { return it.list }

        return executeNetworkCall {
            cacheMutex.withLock {
                cache?.let { return@withLock it.list }
                fetchAndCacheLocked().list
            }
        }
    }

    override suspend fun getExerciseById(id: String): Exercise? {
        cache?.let { return it.byId[id] }

        return executeNetworkCall {
            cacheMutex.withLock {
                val snapshot = cache ?: fetchAndCacheLocked()
                snapshot.byId[id]
            }
        }
    }

    /**
     * Bypasses the RAM cache and fetches a fresh exercise list from the network.
     * Existing cached data is preserved if the refresh call fails.
     */
    suspend fun refreshExercises(): List<Exercise> = executeNetworkCall {
        cacheMutex.withLock {
            fetchAndCacheLocked().list
        }
    }

    suspend fun clearCache() {
        cacheMutex.withLock {
            cache = null
        }
    }

    private suspend fun fetchAndCacheLocked(): ExerciseCache {
        val mapped = apiService.getExercises().mapNotNull { it.toExercise() }
        val snapshot = ExerciseCache(
            list = mapped,
            byId = mapped.associateBy { it.id }
        )
        cache = snapshot
        return snapshot
    }

    private suspend fun <T> executeNetworkCall(block: suspend () -> T): T {
        return try {
            withContext(ioDispatcher) {
                block()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw ExerciseFetchException("Lỗi máy chủ (HTTP ${e.code()})", e)
        } catch (e: JsonDataException) {
            throw ExerciseFetchException("Dữ liệu bài tập không hợp lệ", e)
        } catch (e: JsonEncodingException) {
            throw ExerciseFetchException("Dữ liệu JSON bị lỗi định dạng", e)
        } catch (e: IOException) {
            throw ExerciseFetchException(
                "Không thể kết nối mạng. Vui lòng kiểm tra Internet.",
                e
            )
        }
    }
}
