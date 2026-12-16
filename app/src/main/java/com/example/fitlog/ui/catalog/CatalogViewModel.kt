package com.example.fitlog.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.data.model.calculatePersonalRecords
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Immutable UI state for the Exercise Catalog screen (CAT-02 & OPT-01).
 */
sealed interface CatalogUiState {
    data object Loading : CatalogUiState

    data class Success(
        val exercises: List<Exercise>,
        val totalCount: Int,
        val searchQuery: String = "",
        val selectedMuscleGroup: MuscleGroup? = null,
        val isGridLayout: Boolean = false,
        val personalRecords: Map<String, PersonalRecord> = emptyMap()
    ) : CatalogUiState {
        val hasActiveFilter: Boolean
            get() = searchQuery.isNotBlank() || selectedMuscleGroup != null
    }

    data class Error(
        val message: String
    ) : CatalogUiState
}

/**
 * Filters an [Exercise] list by optional [muscleGroup] and free-text [query]
 * matching exercise name, equipment, or localized muscle group name.
 */
fun filterExercises(
    exercises: List<Exercise>,
    query: String,
    muscleGroup: MuscleGroup?
): List<Exercise> {
    val normalizedQuery = query.trim()
    return exercises.filter { exercise ->
        val matchesMuscle = muscleGroup == null || exercise.muscleGroup == muscleGroup
        val matchesQuery = normalizedQuery.isEmpty() ||
            exercise.name.contains(normalizedQuery, ignoreCase = true) ||
            exercise.equipment.contains(normalizedQuery, ignoreCase = true) ||
            exercise.muscleGroup.displayName.contains(normalizedQuery, ignoreCase = true)
        matchesMuscle && matchesQuery
    }
}

/**
 * ViewModel for CAT-02 & OPT-01: combines exercise data, search query, selected muscle group
 * FilterChip, DataStore List/Grid layout preference, and Personal Records into [CatalogUiState].
 */
class CatalogViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    workoutRepository: WorkoutRepository? = null
) : ViewModel() {

    private sealed interface ExerciseLoadState {
        data object Loading : ExerciseLoadState
        data class Loaded(val exercises: List<Exercise>) : ExerciseLoadState
        data class Failed(val message: String) : ExerciseLoadState
    }

    private val loadState = MutableStateFlow<ExerciseLoadState>(ExerciseLoadState.Loading)
    private val searchQuery = MutableStateFlow("")
    private val selectedMuscleGroup = MutableStateFlow<MuscleGroup?>(null)
    private var loadJob: Job? = null

    private val isGridLayoutFlow = userPreferencesRepository.isGridLayout
        .catch { exception ->
            if (exception is IOException) {
                emit(false)
            } else {
                throw exception
            }
        }

    private val personalRecordsFlow: Flow<Map<String, PersonalRecord>> =
        workoutRepository?.getAllSessionsWithSetsStream()
            ?.map { sessions -> sessions.calculatePersonalRecords() }
            ?: flowOf(emptyMap())

    val uiState: StateFlow<CatalogUiState> = combine(
        loadState,
        searchQuery,
        selectedMuscleGroup,
        isGridLayoutFlow,
        personalRecordsFlow
    ) { exercisesState, query, muscleGroup, isGridLayout, personalRecords ->
        when (exercisesState) {
            is ExerciseLoadState.Loading -> CatalogUiState.Loading
            is ExerciseLoadState.Failed -> CatalogUiState.Error(exercisesState.message)
            is ExerciseLoadState.Loaded -> CatalogUiState.Success(
                exercises = filterExercises(
                    exercises = exercisesState.exercises,
                    query = query,
                    muscleGroup = muscleGroup
                ),
                totalCount = exercisesState.exercises.size,
                searchQuery = query,
                selectedMuscleGroup = muscleGroup,
                isGridLayout = isGridLayout,
                personalRecords = personalRecords
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CatalogUiState.Loading
    )

    init {
        loadExercises()
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onMuscleGroupSelected(muscleGroup: MuscleGroup?) {
        selectedMuscleGroup.value = when {
            muscleGroup == null -> null
            selectedMuscleGroup.value == muscleGroup -> null
            else -> muscleGroup
        }
    }

    fun onClearFilters() {
        searchQuery.value = ""
        selectedMuscleGroup.value = null
    }

    fun setGridLayout(isGrid: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.saveIsGridLayout(isGrid)
        }
    }

    fun onToggleLayout() {
        val currentIsGrid = (uiState.value as? CatalogUiState.Success)?.isGridLayout ?: false
        setGridLayout(!currentIsGrid)
    }

    fun retry() {
        loadExercises()
    }

    private fun loadExercises() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            loadState.value = ExerciseLoadState.Loading
            try {
                val exercises = exerciseRepository.getExercises()
                loadState.value = ExerciseLoadState.Loaded(exercises)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadState.value = ExerciseLoadState.Failed(
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: DEFAULT_ERROR_MESSAGE
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        internal const val DEFAULT_ERROR_MESSAGE =
            "Không thể tải danh sách bài tập. Vui lòng kiểm tra kết nối mạng và thử lại."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as FitLogApplication
                val container = application.container
                CatalogViewModel(
                    exerciseRepository = container.exerciseRepository,
                    userPreferencesRepository = container.userPreferencesRepository,
                    workoutRepository = container.workoutRepository
                )
            }
        }
    }
}
