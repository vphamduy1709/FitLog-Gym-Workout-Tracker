package com.example.fitlog.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.calculatePersonalRecords
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

private const val STOP_TIMEOUT_MILLIS = 5_000L
internal const val DELETE_FAILED_ERROR = "Không xóa được buổi tập. Vui lòng thử lại."

/**
 * ViewModel of the session detail screen. The session id comes from the navigation route
 * `session_detail/{sessionId}` through [SavedStateHandle] (Lesson 7).
 * Combines the target session stream with all sessions to highlight Personal Records (OPT-01).
 */
class SessionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    private val timeZone: TimeZone = TimeZone.getDefault()
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle.get<Long>(SESSION_ID_ARG)) {
        "Missing '$SESSION_ID_ARG' navigation argument"
    }

    private data class DeleteState(val isDeleting: Boolean = false, val errorMessage: String? = null)

    private val deleteState = MutableStateFlow(DeleteState())

    val uiState: StateFlow<SessionDetailUiState> =
        combine(
            workoutRepository.getSessionWithSetsStream(sessionId),
            workoutRepository.getAllSessionsWithSetsStream(),
            deleteState
        ) { session, allSessions, delete ->
            if (session == null) {
                SessionDetailUiState.NotFound
            } else {
                val personalRecords = allSessions.calculatePersonalRecords()
                SessionDetailUiState.Success(
                    detail = session.toDetail(timeZone, personalRecords),
                    isDeleting = delete.isDeleting,
                    errorMessage = delete.errorMessage
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SessionDetailUiState.Loading
        )

    fun deleteSession() {
        if (deleteState.value.isDeleting) return
        deleteState.value = DeleteState(isDeleting = true)
        viewModelScope.launch {
            try {
                workoutRepository.deleteSession(sessionId)
                deleteState.update { it.copy(isDeleting = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                deleteState.value = DeleteState(errorMessage = DELETE_FAILED_ERROR)
            }
        }
    }

    companion object {
        /** Name of the route argument in `FitLogRoutes.SESSION_DETAIL`. */
        const val SESSION_ID_ARG = "sessionId"

        /** Manual DI (Lesson 8): repository from [FitLogApplication.container], id from the back stack entry. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                SessionDetailViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    workoutRepository = application.container.workoutRepository
                )
            }
        }
    }
}

internal fun WorkoutSessionWithSets.toDetail(
    timeZone: TimeZone,
    personalRecords: Map<String, PersonalRecord> = emptyMap()
): SessionDetail =
    SessionDetail(
        sessionId = session.sessionId,
        title = session.title,
        dateText = formatSessionDateTime(session.startTimeMillis, timeZone),
        durationText = formatDuration(session.durationSeconds),
        totalVolumeKg = session.totalVolumeKg,
        exercises = sets.groupByExercise(),
        shareText = toShareText(timeZone),
        personalRecords = personalRecords
    )
