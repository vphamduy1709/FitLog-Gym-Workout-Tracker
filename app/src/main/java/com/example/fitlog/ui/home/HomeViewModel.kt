package com.example.fitlog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.CustomRoutine
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.data.model.WorkoutSessionWithSets
import com.example.fitlog.data.model.calculateSessionVolume
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.ui.catalog.filterExercises
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

private const val STOP_TIMEOUT_MILLIS = 5_000L
internal const val ONE_WEEK_MILLIS = 7L * 24 * 60 * 60 * 1000
internal const val ROUTINE_EMPTY_TITLE_ERROR = "Vui lòng nhập tên cho Routine của bạn."
internal const val ROUTINE_NO_EXERCISE_ERROR = "Hãy chọn ít nhất 1 bài tập yêu thích để lưu Routine."
private const val ROUTINE_LOAD_EXERCISES_ERROR =
    "Không tải được danh sách bài tập. Vui lòng kiểm tra mạng và thử lại."

/**
 * ViewModel của màn hình Trang chủ (HOME-01, OPT-02, OPT-03).
 *
 * Kết hợp dữ liệu thống kê buổi tập từ [WorkoutRepository] với tùy chọn giao diện Sáng / Tối,
 * Dynamic Color và danh sách Routine cá nhân từ [UserPreferencesRepository] bằng `combine` + `stateIn` (Lesson 9).
 */
class HomeViewModel(
    workoutRepository: WorkoutRepository,
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val exerciseRepository: ExerciseRepository? = null,
    private val currentTimeProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val localThemeMode = MutableStateFlow(ThemeMode.SYSTEM)
    private val localDynamicColor = MutableStateFlow(true)
    private val localCustomRoutines = MutableStateFlow<List<CustomRoutine>>(emptyList())
    private val routineCreatorState = MutableStateFlow(RoutineCreatorState())

    private var cachedExercises: List<Exercise>? = null
    private var loadExercisesJob: Job? = null

    private val weeklyStatsFlow: Flow<WeeklyStats> =
        workoutRepository.getAllSessionsWithSetsStream().map { sessions ->
            calculateWeeklyStats(
                sessions = sessions,
                nowMillis = currentTimeProvider()
            )
        }

    private val customRoutinesSource: Flow<List<CustomRoutine>> =
        userPreferencesRepository?.customRoutines ?: localCustomRoutines

    private val customPresetRoutinesFlow: Flow<List<PresetRoutine>> =
        customRoutinesSource.map { list ->
            list.map { it.toPresetRoutine() }
        }

    private val themeModeFlow: Flow<ThemeMode> =
        userPreferencesRepository?.themeMode ?: localThemeMode

    private val dynamicColorFlow: Flow<Boolean> =
        userPreferencesRepository?.dynamicColor ?: localDynamicColor

    val uiState: StateFlow<HomeUiState> = combine(
        weeklyStatsFlow,
        customPresetRoutinesFlow,
        themeModeFlow,
        dynamicColorFlow,
        routineCreatorState
    ) { stats, customRoutines, themeMode, dynamicColor, creator ->
        HomeUiState(
            weeklyStats = stats,
            customRoutines = customRoutines,
            presetRoutines = DEFAULT_PRESET_ROUTINES,
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            routineCreator = creator
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState()
    )

    // region Giao diện Sáng / Tối & Dynamic Color (OPT-03)

    fun selectThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            val prefs = userPreferencesRepository
            if (prefs != null) {
                prefs.saveThemeMode(themeMode)
            } else {
                localThemeMode.value = themeMode
            }
        }
    }

    /** Đảo nhanh giữa giao diện Sáng và Tối khi bấm nút trên góc trên Trang chủ. */
    fun toggleDarkTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        selectThemeMode(nextMode)
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = userPreferencesRepository
            if (prefs != null) {
                prefs.saveDynamicColor(enabled)
            } else {
                localDynamicColor.value = enabled
            }
        }
    }

    // endregion

    // region Tạo & xóa Routine mẫu cá nhân (OPT-02)

    fun openCreateRoutineSheet() {
        val existingCatalog = cachedExercises
        if (existingCatalog != null) {
            routineCreatorState.value = RoutineCreatorState(
                isOpen = true,
                filteredExercises = existingCatalog
            )
        } else {
            routineCreatorState.value = RoutineCreatorState(
                isOpen = true,
                isLoadingExercises = true
            )
            loadRoutineExercises()
        }
    }

    fun retryLoadRoutineExercises() {
        loadRoutineExercises()
    }

    fun dismissCreateRoutineSheet() {
        loadExercisesJob?.cancel()
        routineCreatorState.value = RoutineCreatorState()
    }

    fun updateRoutineTitle(title: String) {
        routineCreatorState.update { state ->
            state.copy(title = title, validationError = null)
        }
    }

    fun updateRoutineSubtitle(subtitle: String) {
        routineCreatorState.update { state ->
            state.copy(subtitle = subtitle)
        }
    }

    fun updateRoutineSearchQuery(query: String) {
        val catalog = cachedExercises.orEmpty()
        routineCreatorState.update { state ->
            state.copy(
                searchQuery = query,
                filteredExercises = filterExercises(
                    exercises = catalog,
                    query = query,
                    muscleGroup = state.selectedMuscleGroup
                )
            )
        }
    }

    fun selectRoutineMuscleGroup(muscleGroup: MuscleGroup?) {
        val catalog = cachedExercises.orEmpty()
        routineCreatorState.update { state ->
            val nextGroup = when {
                muscleGroup == null -> null
                state.selectedMuscleGroup == muscleGroup -> null
                else -> muscleGroup
            }
            state.copy(
                selectedMuscleGroup = nextGroup,
                filteredExercises = filterExercises(
                    exercises = catalog,
                    query = state.searchQuery,
                    muscleGroup = nextGroup
                )
            )
        }
    }

    fun toggleRoutineExercise(exercise: Exercise) {
        routineCreatorState.update { state ->
            val isAlreadySelected = state.selectedExercises.any { it.id == exercise.id }
            val updatedSelection = if (isAlreadySelected) {
                state.selectedExercises.filterNot { it.id == exercise.id }
            } else {
                state.selectedExercises + exercise
            }
            state.copy(
                selectedExercises = updatedSelection,
                validationError = null
            )
        }
    }

    fun saveCustomRoutine() {
        val creator = routineCreatorState.value
        val trimmedTitle = creator.title.trim()
        if (trimmedTitle.isEmpty()) {
            routineCreatorState.update { it.copy(validationError = ROUTINE_EMPTY_TITLE_ERROR) }
            return
        }
        if (creator.selectedExercises.isEmpty()) {
            routineCreatorState.update { it.copy(validationError = ROUTINE_NO_EXERCISE_ERROR) }
            return
        }

        val trimmedSubtitle = creator.subtitle.trim()
        val finalSubtitle = if (trimmedSubtitle.isNotEmpty()) {
            trimmedSubtitle
        } else {
            creator.selectedExercises
                .map { it.muscleGroup.displayName }
                .distinct()
                .joinToString(" - ")
        }

        val exerciseIds = creator.selectedExercises.map { it.id }
        val exerciseNames = creator.selectedExercises.map { it.name }

        viewModelScope.launch {
            val currentList = customRoutinesSource.first()
            val baseId = "custom_${currentTimeProvider()}"
            val uniqueId = if (currentList.any { it.id == baseId }) {
                "${baseId}_${currentList.size + 1}"
            } else {
                baseId
            }

            val newRoutine = CustomRoutine(
                id = uniqueId,
                title = trimmedTitle,
                subtitle = finalSubtitle,
                exerciseIds = exerciseIds,
                exerciseNames = exerciseNames
            )
            val updatedList = listOf(newRoutine) + currentList
            persistCustomRoutines(updatedList)
            routineCreatorState.value = RoutineCreatorState()
        }
    }

    fun deleteCustomRoutine(routineId: String) {
        viewModelScope.launch {
            val currentList = customRoutinesSource.first()
            val updatedList = currentList.filterNot { it.id == routineId }
            persistCustomRoutines(updatedList)
        }
    }

    private suspend fun persistCustomRoutines(routines: List<CustomRoutine>) {
        val prefs = userPreferencesRepository
        if (prefs != null) {
            prefs.saveCustomRoutines(routines)
        } else {
            localCustomRoutines.value = routines
        }
    }

    private fun loadRoutineExercises() {
        loadExercisesJob?.cancel()
        val repo = exerciseRepository
        if (repo == null) {
            routineCreatorState.update { state ->
                state.copy(
                    isLoadingExercises = false,
                    loadError = ROUTINE_LOAD_EXERCISES_ERROR
                )
            }
            return
        }

        routineCreatorState.update { state ->
            state.copy(isLoadingExercises = true, loadError = null)
        }

        loadExercisesJob = viewModelScope.launch {
            try {
                val exercises = repo.getExercises()
                cachedExercises = exercises
                routineCreatorState.update { state ->
                    if (!state.isOpen) {
                        state
                    } else {
                        state.copy(
                            isLoadingExercises = false,
                            loadError = null,
                            filteredExercises = filterExercises(
                                exercises = exercises,
                                query = state.searchQuery,
                                muscleGroup = state.selectedMuscleGroup
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val message = e.message?.takeIf { it.isNotBlank() } ?: ROUTINE_LOAD_EXERCISES_ERROR
                routineCreatorState.update { state ->
                    state.copy(isLoadingExercises = false, loadError = message)
                }
            } catch (_: Exception) {
                routineCreatorState.update { state ->
                    state.copy(isLoadingExercises = false, loadError = ROUTINE_LOAD_EXERCISES_ERROR)
                }
            }
        }
    }

    // endregion

    companion object {
        /** Manual DI (Lesson 8): lấy các Repository từ [FitLogApplication.container]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                val container = application.container
                HomeViewModel(
                    workoutRepository = container.workoutRepository,
                    userPreferencesRepository = container.userPreferencesRepository,
                    exerciseRepository = container.exerciseRepository
                )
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
