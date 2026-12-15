package com.example.fitlog.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Trang chủ", Icons.Filled.Home),
    CATALOG("catalog", "Thư viện", Icons.Filled.FitnessCenter),
    LOGGER("logger", "Tập luyện", Icons.Filled.PlayArrow),
    HISTORY("history", "Lịch sử", Icons.Filled.History)
}

object FitLogRoutes {
    const val EXERCISE_DETAIL = "exercise_detail/{exerciseId}"
    const val SESSION_DETAIL = "session_detail/{sessionId}"

    fun exerciseDetail(exerciseId: String): String {
        // Dùng URLEncoder (Java chuẩn) thay cho Uri.encode() để mã hóa ID có dấu '/' hoặc khoảng trắng
        // (VD: "90/90_Hamstring") mà vẫn chạy được trong JVM unit test không cần Android framework.
        // Đổi '+' sang '%20' vì đường dẫn (path) của Navigation Compose giải mã '%20' thành khoảng trắng.
        val encodedId = URLEncoder
            .encode(exerciseId, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return "exercise_detail/$encodedId"
    }
    fun sessionDetail(sessionId: Long): String = "session_detail/$sessionId"
}
