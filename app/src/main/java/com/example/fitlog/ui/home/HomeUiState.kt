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
 * Danh sách [exerciseIds] khớp trực tiếp với trường `id` của API `free-exercise-db`
 * để màn Logger nạp đúng bài tập thật khi người dùng chọn Preset (INT-01).
 */
data class PresetRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val exerciseIds: List<String>,
    val exerciseNames: List<String>
)

/**
 * 4 lịch tập mẫu cố định theo đặc tả HOME-01 & INT-01 (Push, Pull, Leg, Full Body).
 */
val DEFAULT_PRESET_ROUTINES: List<PresetRoutine> = listOf(
    PresetRoutine(
        id = "push_day",
        title = "Push Day",
        subtitle = "Ngực - Vai - Tay sau",
        exerciseIds = listOf(
            "Barbell_Bench_Press_-_Medium_Grip",
            "Incline_Dumbbell_Press",
            "Barbell_Shoulder_Press"
        ),
        exerciseNames = listOf(
            "Barbell Bench Press - Medium Grip",
            "Incline Dumbbell Press",
            "Barbell Shoulder Press"
        )
    ),
    PresetRoutine(
        id = "pull_day",
        title = "Pull Day",
        subtitle = "Lưng - Tay trước",
        exerciseIds = listOf(
            "Bent_Over_Barbell_Row",
            "Wide-Grip_Lat_Pulldown",
            "Dumbbell_Bicep_Curl"
        ),
        exerciseNames = listOf(
            "Bent Over Barbell Row",
            "Wide-Grip Lat Pulldown",
            "Dumbbell Bicep Curl"
        )
    ),
    PresetRoutine(
        id = "leg_day",
        title = "Leg Day",
        subtitle = "Chân - Mông",
        exerciseIds = listOf(
            "Barbell_Squat",
            "Romanian_Deadlift",
            "Bodyweight_Walking_Lunge"
        ),
        exerciseNames = listOf(
            "Barbell Squat",
            "Romanian Deadlift",
            "Bodyweight Walking Lunge"
        )
    ),
    PresetRoutine(
        id = "full_body",
        title = "Full Body",
        subtitle = "Toàn thân",
        exerciseIds = listOf(
            "Barbell_Squat",
            "Barbell_Bench_Press_-_Medium_Grip",
            "Bent_Over_Barbell_Row",
            "Barbell_Shoulder_Press",
            "Plank"
        ),
        exerciseNames = listOf(
            "Barbell Squat",
            "Barbell Bench Press - Medium Grip",
            "Bent Over Barbell Row",
            "Barbell Shoulder Press",
            "Plank"
        )
    )
)

/** Tìm nhanh PresetRoutine theo `id` khi điều hướng từ Home sang Logger. */
fun findPresetRoutineById(id: String?): PresetRoutine? {
    if (id == null) return null
    return DEFAULT_PRESET_ROUTINES.firstOrNull { it.id == id }
}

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
