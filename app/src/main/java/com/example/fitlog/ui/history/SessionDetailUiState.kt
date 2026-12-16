package com.example.fitlog.ui.history

import com.example.fitlog.data.model.PersonalRecord

/** A saved session, formatted for the detail screen. */
data class SessionDetail(
    val sessionId: Long,
    val title: String,
    val dateText: String,
    val durationText: String,
    val totalVolumeKg: Double,
    val exercises: List<ExerciseSets>,
    val shareText: String,
    val personalRecords: Map<String, PersonalRecord> = emptyMap()
)

/** Immutable state of the session detail screen. */
sealed interface SessionDetailUiState {
    data object Loading : SessionDetailUiState

    /** The session does not exist (anymore), e.g. right after it was deleted. */
    data object NotFound : SessionDetailUiState

    data class Success(
        val detail: SessionDetail,
        val isDeleting: Boolean = false,
        val errorMessage: String? = null
    ) : SessionDetailUiState
}
