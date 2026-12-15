package com.example.fitlog.ui.catalog

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val YOUTUBE_SEARCH_BASE_URL = "https://www.youtube.com/results?search_query="
private const val DEFAULT_TUTORIAL_SUFFIX = "exercise tutorial"

/**
 * Builds a YouTube search URL targeting instructional videos for [exerciseName].
 * Pure JVM function so query encoding can be unit-tested without Android framework stubs.
 */
fun buildYouTubeSearchUrl(exerciseName: String): String {
    // Gộp nhiều khoảng trắng liên tiếp (nếu có) thành 1 dấu cách trước khi tạo từ khóa tìm kiếm.
    val normalizedName = exerciseName.trim().replace(Regex("\\s+"), " ")
    val query = if (normalizedName.isEmpty()) {
        DEFAULT_TUTORIAL_SUFFIX
    } else {
        "$normalizedName $DEFAULT_TUTORIAL_SUFFIX"
    }
    // Dùng URLEncoder (Java chuẩn) để mã hóa ký tự đặc biệt ('&', '/', dấu cách) cho tham số query URL
    // và có thể viết JVM unit test trực tiếp mà không cần Android framework.
    val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
    return YOUTUBE_SEARCH_BASE_URL + encodedQuery
}

/**
 * Creates an Implicit Intent ([Intent.ACTION_VIEW]) pointing to YouTube search results
 * for [exerciseName] (Lesson 7).
 */
fun createYouTubeSearchIntent(exerciseName: String): Intent =
    Intent(Intent.ACTION_VIEW, buildYouTubeSearchUrl(exerciseName).toUri())

/**
 * Opens YouTube (or a web browser fallback) to search for tutorial videos of [exerciseName]
 * via an Implicit Intent ([Intent.ACTION_VIEW] - Lesson 7).
 */
fun Context.openExerciseVideoOnYouTube(exerciseName: String) {
    val viewIntent = createYouTubeSearchIntent(exerciseName)
    try {
        startActivity(viewIntent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            this,
            "Không tìm thấy YouTube hoặc trình duyệt để xem video.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
