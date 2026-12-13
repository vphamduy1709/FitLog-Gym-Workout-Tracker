package com.example.fitlog.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.TimeZone

private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * ViewModel of the History list (Lesson 9: Room `Flow` turned into a [StateFlow] with
 * `stateIn(WhileSubscribed(5_000))`, so the list updates by itself after a workout is saved or deleted,
 * and the upstream query stops 5 s after the screen goes away but survives a rotation).
 */
class HistoryViewModel(
    workoutRepository: WorkoutRepository,
    private val timeZone: TimeZone = TimeZone.getDefault()
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> =
        workoutRepository.getAllSessionsWithSetsStream()
            .map { sessions ->
                if (sessions.isEmpty()) {
                    HistoryUiState.Empty
                } else {
                    HistoryUiState.Success(
                        sessions
                            .sortedByDescending { it.session.startTimeMillis }
                            .map { it.toSummary(timeZone) }
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = HistoryUiState.Loading
            )

    companion object {
        /** Manual DI (Lesson 8): pulls the repository from [FitLogApplication.container]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                HistoryViewModel(workoutRepository = application.container.workoutRepository)
            }
        }
    }
}

internal fun WorkoutSessionWithSets.toSummary(timeZone: TimeZone): SessionSummary =
    SessionSummary(
        sessionId = session.sessionId,
        title = session.title,
        dateText = formatSessionDateTime(session.startTimeMillis, timeZone),
        durationText = formatDuration(session.durationSeconds),
        exerciseCount = sets.countExercises(),
        totalVolumeKg = session.totalVolumeKg
    )
