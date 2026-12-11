package com.example.fitlog.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

const val EXERCISE_API_BASE_URL =
    "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/"

private const val NETWORK_TIMEOUT_SECONDS = 15L

interface ExerciseApiService {
    @GET("dist/exercises.json")
    suspend fun getExercises(): List<ExerciseDto>
}

fun createExerciseApiService(
    baseUrl: String = EXERCISE_API_BASE_URL
): ExerciseApiService {
    val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ExerciseApiService::class.java)
}
