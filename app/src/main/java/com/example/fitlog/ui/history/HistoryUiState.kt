package com.example.fitlog.ui.history

/** One card of the History list, already formatted for display. */
data class SessionSummary(
    val sessionId: Long,
    val title: String,
    val dateText: String,
    val durationText: String,
    val exerciseCount: Int,
    val totalVolumeKg: Double
)

/** Immutable state of the History list (Lesson 7: `UiState` exposed as `StateFlow`). */
sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data class Success(val sessions: List<SessionSummary>) : HistoryUiState
}
