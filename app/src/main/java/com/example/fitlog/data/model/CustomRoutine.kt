package com.example.fitlog.data.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Lịch tập mẫu cá nhân do người dùng tự tạo và lưu ở Trang chủ (OPT-02 — Lesson 3: data class).
 */
data class CustomRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val exerciseIds: List<String>,
    val exerciseNames: List<String>
)

private val customRoutineMoshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

// Dùng Types.newParameterizedType của Moshi để tạo kiểu dữ liệu List<CustomRoutine>
// giúp chuyển danh sách Routine sang chuỗi JSON và ngược lại để lưu vào Preferences DataStore.
private val customRoutineListType = Types.newParameterizedType(
    List::class.java,
    CustomRoutine::class.java
)

private val customRoutineListAdapter =
    customRoutineMoshi.adapter<List<CustomRoutine>>(customRoutineListType)

fun encodeCustomRoutinesJson(routines: List<CustomRoutine>): String {
    return customRoutineListAdapter.toJson(routines)
}

fun decodeCustomRoutinesJson(json: String?): List<CustomRoutine> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        customRoutineListAdapter.fromJson(json) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}
