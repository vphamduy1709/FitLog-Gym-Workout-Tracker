package com.example.fitlog.ui.home

import java.util.Locale

/**
 * Thống kê tập luyện trong 7 ngày gần nhất (Lesson 3: data class).
 */
data class WeeklyStats(
    val sessionCount: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val totalSets: Int = 0
)

/**
 * Một lịch tập mẫu (Preset Routine) hiển thị trên màn hình Trang chủ.
 * Ở INT-01, danh sách bài tập và tên của routine này sẽ được nạp sang màn Logger.
 */
data class PresetRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val exerciseNames: List<String>
)

/**
 * 4 lịch tập mẫu cố định theo đặc tả HOME-01 (Push, Pull, Leg, Full Body).
 */
val DEFAULT_PRESET_ROUTINES: List<PresetRoutine> = listOf(
    PresetRoutine(
        id = "push_day",
        title = "Push Day",
        subtitle = "Ngực - Vai - Tay sau",
        exerciseNames = listOf(
            "Barbell Bench Press",
            "Incline Dumbbell Press",
            "Overhead Press"
        )
    ),
    PresetRoutine(
        id = "pull_day",
        title = "Pull Day",
        subtitle = "Lưng - Tay trước",
        exerciseNames = listOf(
            "Bent-Over Barbell Row",
            "Lat Pulldown",
            "Dumbbell Bicep Curl"
        )
    ),
    PresetRoutine(
        id = "leg_day",
        title = "Leg Day",
        subtitle = "Chân - Mông",
        exerciseNames = listOf(
            "Barbell Back Squat",
            "Romanian Deadlift",
            "Walking Lunges"
        )
    ),
    PresetRoutine(
        id = "full_body",
        title = "Full Body",
        subtitle = "Toàn thân",
        exerciseNames = listOf(
            "Barbell Back Squat",
            "Barbell Bench Press",
            "Bent-Over Barbell Row",
            "Overhead Press",
            "Forearm Plank"
        )
    )
)

/**
 * Trạng thái UI bất biến của màn hình Trang chủ (Lesson 7: UiState).
 */
data class HomeUiState(
    val weeklyStats: WeeklyStats = WeeklyStats(),
    val presetRoutines: List<PresetRoutine> = DEFAULT_PRESET_ROUTINES
)

/**
 * Định dạng tổng Volume gọn gàng: 2400.0 -> "2400", 1250.5 -> "1250.5".
 */
fun formatVolumeKg(volumeKg: Double): String {
    return if (volumeKg % 1.0 == 0.0) {
        volumeKg.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", volumeKg)
    }
}
