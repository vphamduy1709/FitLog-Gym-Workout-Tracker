package com.example.fitlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.calculateSessionVolume
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val STOP_TIMEOUT_MILLIS = 5_000L
internal const val ONE_WEEK_MILLIS = 7L * 24 * 60 * 60 * 1000

/**
 * ViewModel của màn hình Trang chủ (HOME-01).
 *
 * Dùng Flow từ [WorkoutRepository] và chuyển thành [StateFlow] bằng `stateIn(WhileSubscribed)`
 * (Lesson 9), nhờ đó thẻ thống kê tự động cập nhật khi có buổi tập mới hoặc khi xóa buổi tập.
 */
class HomeViewModel(
    workoutRepository: WorkoutRepository,
    private val currentTimeProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        workoutRepository.getAllSessionsWithSetsStream()
            .map { sessions ->
                val stats = calculateWeeklyStats(
                    sessions = sessions,
                    nowMillis = currentTimeProvider()
                )
                HomeUiState(
                    weeklyStats = stats,
                    presetRoutines = DEFAULT_PRESET_ROUTINES
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = HomeUiState()
            )

    companion object {
        /** Manual DI (Lesson 8): lấy [WorkoutRepository] từ [FitLogApplication.container]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                HomeViewModel(workoutRepository = application.container.workoutRepository)
            }
        }
    }
}

/**
 * Tính số buổi tập, tổng Volume (bằng hàm mở rộng `calculateSessionVolume`) và tổng số hiệp
 * hoàn thành trong 7 ngày gần nhất (Lesson 1–3: `filter`, `flatMap`, `count`).
 */
fun calculateWeeklyStats(
    sessions: List<WorkoutSessionWithSets>,
    nowMillis: Long
): WeeklyStats {
    val weekStartMillis = nowMillis - ONE_WEEK_MILLIS
    val weeklySessions = sessions.filter { item ->
        item.session.startTimeMillis in weekStartMillis..nowMillis
    }
    val weeklySets = weeklySessions.flatMap { it.sets }
    val totalVolumeKg = weeklySets.calculateSessionVolume()
    val totalSets = weeklySets.count { it.isCompleted && it.reps > 0 }

    return WeeklyStats(
        sessionCount = weeklySessions.size,
        totalVolumeKg = totalVolumeKg,
        totalSets = totalSets
    )
}
