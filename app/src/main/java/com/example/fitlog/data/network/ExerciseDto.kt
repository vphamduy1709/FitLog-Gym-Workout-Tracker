package com.example.fitlog.data.network

import com.squareup.moshi.Json

/**
 * Raw JSON Data Transfer Object matching the yuhonas/free-exercise-db schema (`dist/exercises.json`).
 * Properties are nullable with safe defaults to avoid crashes when individual records omit fields.
 */
data class ExerciseDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "equipment") val equipment: String? = null,
    @Json(name = "primaryMuscles") val primaryMuscles: List<String>? = null,
    @Json(name = "secondaryMuscles") val secondaryMuscles: List<String>? = null,
    @Json(name = "instructions") val instructions: List<String>? = null,
    @Json(name = "images") val images: List<String>? = null
)
