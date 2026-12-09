package com.example.fitlog.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector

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

    fun exerciseDetail(exerciseId: String): String = "exercise_detail/$exerciseId"
    fun sessionDetail(sessionId: Long): String = "session_detail/$sessionId"
}
