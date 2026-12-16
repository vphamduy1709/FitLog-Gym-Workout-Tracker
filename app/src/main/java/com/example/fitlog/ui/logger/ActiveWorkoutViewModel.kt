package com.example.fitlog.ui.logger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fitlog.FitLogApplication
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.WorkoutSession
import com.example.fitlog.data.model.calculatePersonalRecords
import com.example.fitlog.data.model.calculateSessionVolume
import com.example.fitlog.data.repository.ExerciseRepository
import com.example.fitlog.data.repository.UserPreferencesRepository
import com.example.fitlog.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

private const val TICK_MILLIS = 1_000L
private const val REST_EXTENSION_SECONDS = 15
private const val DEFAULT_LOAD_ERROR = "Không tải được danh sách bài tập."
internal const val PRESET_NOT_FOUND_ERROR = "Không tìm thấy bài tập nào cho lịch tập mẫu này."
internal const val NO_COMPLETED_SET_ERROR =
    "Hãy tick hoàn thành ít nhất 1 hiệp (có số reps) trước khi kết thúc buổi tập."
internal const val SAVE_FAILED_ERROR = "Không lưu được buổi tập. Vui lòng thử lại."

/**
 * ViewModel of the Active Workout Logger (Lesson 7: survives configuration changes,
 * exposes an immutable [StateFlow] of [ActiveWorkoutUiState]; Lesson 8: coroutine timers;
 * Lesson 9: rest length from Preferences DataStore, workout saved through [WorkoutRepository]).
 *
 * @param clock current time in millis, injectable so tests can use virtual time.
 */
class ActiveWorkoutViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    private data class PresetRequest(
        val title: String,
        val exerciseIds: List<String>
    )

    private var nextSetId = 1L
    private var timerJob: Job? = null
    private var restJob: Job? = null
    private var restEndMillis = 0L
    private var pickerJob: Job? = null
    private var presetJob: Job? = null
    private var lastPresetRequest: PresetRequest? = null
    private var allExercises: List<Exercise>? = null

    init {
        viewModelScope.launch {
            userPreferencesRepository.defaultRestSeconds.collect { seconds ->
                _uiState.update { it.copy(defaultRestSeconds = seconds) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getAllSessionsWithSetsStream().collect { sessions ->
                _uiState.update { state ->
                    state.copy(personalRecords = sessions.calculatePersonalRecords())
                }
            }
        }
    }

    // region Preset routine (Home -> Logger)

    /**
     * Bắt đầu buổi tập từ một Preset Routine ở Home (INT-01):
     * lưu tên Preset làm tiêu đề buổi tập và nạp các bài tập thật từ [exerciseRepository].
     */
    fun startPresetRoutine(title: String, exerciseIds: List<String>) {
        val request = PresetRequest(title = title, exerciseIds = exerciseIds)
        lastPresetRequest = request
        loadPresetRoutine(request)
    }

    /** Thử nạp lại Preset Routine sau khi gặp lỗi mạng. */
    fun retryLoadPreset() {
        val request = lastPresetRequest ?: return
        loadPresetRoutine(request)
    }

    private fun loadPresetRoutine(request: PresetRequest) {
        presetJob?.cancel()
        pickerJob?.cancel()
        timerJob?.cancel()
        restJob?.cancel()

        _uiState.update { current ->
            ActiveWorkoutUiState(
                workoutTitle = request.title,
                defaultRestSeconds = current.defaultRestSeconds,
                personalRecords = current.personalRecords,
                isLoadingPreset = true
            )
        }

        presetJob = viewModelScope.launch {
            try {
                val catalog = allExercises ?: exerciseRepository.getExercises()
                allExercises = catalog

                val exercisesById = catalog.associateBy { it.id }
                val matchedExercises = request.exerciseIds
                    .distinct()
                    .mapNotNull { id -> exercisesById[id] }

                if (matchedExercises.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            isLoadingPreset = false,
                            presetError = PRESET_NOT_FOUND_ERROR
                        )
                    }
                    return@launch
                }

                val loggedExercises = matchedExercises.map { exercise ->
                    LoggedExercise(
                        exerciseId = exercise.id,
                        exerciseName = exercise.name,
                        muscleGroup = exercise.muscleGroup,
                        sets = listOf(SetInput(id = nextSetId++))
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        startTimeMillis = clock(),
                        elapsedSeconds = 0L,
                        exercises = loggedExercises,
                        isLoadingPreset = false,
                        presetError = null
                    )
                }
                startTimerIfNeeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { state ->
                    state.copy(
                        isLoadingPreset = false,
                        presetError = e.message ?: DEFAULT_LOAD_ERROR
                    )
                }
            }
        }
    }

    // endregion

    // region Exercise picker (ModalBottomSheet)

    fun openExercisePicker() {
        val cached = allExercises
        if (cached != null) {
            _uiState.update { it.copy(picker = ExercisePickerState.Success("", cached)) }
        } else {
            loadExercises()
        }
    }

    fun retryLoadExercises() = loadExercises()

    fun dismissExercisePicker() {
        pickerJob?.cancel()
        _uiState.update { it.copy(picker = ExercisePickerState.Hidden) }
    }

    fun updatePickerQuery(query: String) {
        val source = allExercises ?: return
        _uiState.update { state ->
            if (state.picker !is ExercisePickerState.Success) return@update state
            state.copy(picker = ExercisePickerState.Success(query, source.filterByName(query)))
        }
    }

    private fun loadExercises() {
        pickerJob?.cancel()
        _uiState.update { it.copy(picker = ExercisePickerState.Loading) }
        pickerJob = viewModelScope.launch {
            val newPicker = try {
                val exercises = exerciseRepository.getExercises()
                allExercises = exercises
                ExercisePickerState.Success("", exercises)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                ExercisePickerState.Error(e.message ?: DEFAULT_LOAD_ERROR)
            }
            _uiState.update { state ->
                if (state.picker == ExercisePickerState.Hidden) state else state.copy(picker = newPicker)
            }
        }
    }

    // endregion

    // region Exercises & sets

    /**
     * Adds [exercise] with one empty set and closes the picker.
     * Adding an exercise that is already in the workout is ignored.
     * The elapsed timer starts with the first exercise.
     */
    fun addExercise(exercise: Exercise) {
        _uiState.update { state ->
            val alreadyAdded = state.exercises.any { it.exerciseId == exercise.id }
            val exercises = if (alreadyAdded) {
                state.exercises
            } else {
                state.exercises + LoggedExercise(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    sets = listOf(SetInput(id = nextSetId++))
                )
            }
            state.copy(
                exercises = exercises,
                picker = ExercisePickerState.Hidden,
                presetError = null,
                startTimeMillis = state.startTimeMillis ?: clock()
            )
        }
        pickerJob?.cancel()
        startTimerIfNeeded()
    }

    /** Adds a set pre-filled with the weight and reps of the previous set. */
    fun addSet(exerciseId: String) {
        updateExercise(exerciseId) { exercise ->
            val previous = exercise.sets.lastOrNull()
            val newSet = SetInput(
                id = nextSetId++,
                weightText = previous?.weightText.orEmpty(),
                repsText = previous?.repsText.orEmpty()
            )
            exercise.copy(sets = exercise.sets + newSet)
        }
    }

    fun removeSet(exerciseId: String, setId: Long) {
        updateExercise(exerciseId) { exercise ->
            exercise.copy(sets = exercise.sets.filterNot { it.id == setId })
        }
    }

    fun updateWeight(exerciseId: String, setId: Long, input: String) {
        updateSet(exerciseId, setId) { it.copy(weightText = sanitizeWeightInput(input)) }
    }

    fun updateReps(exerciseId: String, setId: Long, input: String) {
        updateSet(exerciseId, setId) { it.copy(repsText = sanitizeRepsInput(input)) }
    }

    /**
     * Marks a set as done or not done. Ticking a set (not done -> done) starts a new rest
     * countdown; unticking leaves a running countdown alone.
     */
    fun toggleSetCompleted(exerciseId: String, setId: Long, isCompleted: Boolean) {
        val wasCompleted = _uiState.value.exercises
            .firstOrNull { it.exerciseId == exerciseId }
            ?.sets?.firstOrNull { it.id == setId }
            ?.isCompleted
            ?: return
        updateSet(exerciseId, setId) { it.copy(isCompleted = isCompleted) }
        if (isCompleted && !wasCompleted) {
            _uiState.update { it.copy(finishError = null) }
            startRestTimer()
        }
    }

    private fun updateExercise(exerciseId: String, transform: (LoggedExercise) -> LoggedExercise) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { exercise ->
                    if (exercise.exerciseId == exerciseId) transform(exercise) else exercise
                }
            )
        }
    }

    private fun updateSet(exerciseId: String, setId: Long, transform: (SetInput) -> SetInput) {
        updateExercise(exerciseId) { exercise ->
            exercise.copy(sets = exercise.sets.map { set -> if (set.id == setId) transform(set) else set })
        }
    }

    // endregion

    // region Elapsed timer

    /**
     * Elapsed time is derived from [ActiveWorkoutUiState.startTimeMillis] instead of counting ticks,
     * so it stays accurate even if a tick is delayed.
     */
    private fun startTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        val start = _uiState.value.startTimeMillis ?: return
        timerJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = ((clock() - start) / 1_000L).coerceAtLeast(0L)
                _uiState.update { it.copy(elapsedSeconds = elapsed) }
                delay(TICK_MILLIS)
            }
        }
    }

    // endregion

    // region Rest timer

    /** Saves the preferred rest length (60/90/120 s) to DataStore; used by the next rest. */
    fun selectRestDuration(seconds: Int) {
        viewModelScope.launch { userPreferencesRepository.saveDefaultRestSeconds(seconds) }
    }

    /** Adds 15 seconds to the running rest. */
    fun addRestTime() {
        val current = _uiState.value.restTimer ?: return
        restEndMillis += REST_EXTENSION_SECONDS * TICK_MILLIS
        _uiState.update {
            it.copy(
                restTimer = current.copy(
                    remainingSeconds = current.remainingSeconds + REST_EXTENSION_SECONDS,
                    totalSeconds = current.totalSeconds + REST_EXTENSION_SECONDS
                )
            )
        }
    }

    /** Ends the rest immediately. */
    fun skipRest() {
        restJob?.cancel()
        _uiState.update { it.copy(restTimer = null) }
    }

    /**
     * Restarts the countdown from the DataStore rest length. Like the elapsed timer, the remaining
     * time is derived from a fixed end time, and the loop runs in `viewModelScope` so it keeps
     * counting through rotation.
     */
    private fun startRestTimer() {
        val totalSeconds = _uiState.value.defaultRestSeconds
        restJob?.cancel()
        restEndMillis = clock() + totalSeconds * TICK_MILLIS
        _uiState.update { it.copy(restTimer = RestTimerState(totalSeconds, totalSeconds)) }
        restJob = viewModelScope.launch {
            while (isActive) {
                val remainingMillis = restEndMillis - clock()
                if (remainingMillis <= 0L) {
                    _uiState.update { it.copy(restTimer = null) }
                    break
                }
                // Round up so the bar shows "1" during the last second, never "0".
                val remainingSeconds = ((remainingMillis + TICK_MILLIS - 1) / TICK_MILLIS).toInt()
                _uiState.update { state ->
                    val timer = state.restTimer ?: return@update state
                    state.copy(restTimer = timer.copy(remainingSeconds = remainingSeconds))
                }
                delay(TICK_MILLIS)
            }
        }
    }

    // endregion

    // region Finish workout

    /**
     * Validates that at least one set is completed, computes the total volume and saves the
     * session. On success the logger is reset and [ActiveWorkoutUiState.savedSessionId] is set
     * so the screen can navigate to History.
     */
    fun finishWorkout() {
        val state = _uiState.value
        if (state.isSaving) return
        val sets = state.exercises.toCompletedWorkoutSets()
        if (sets.isEmpty()) {
            _uiState.update { it.copy(finishError = NO_COMPLETED_SET_ERROR) }
            return
        }
        val now = clock()
        val start = state.startTimeMillis ?: now
        val presetTitle = state.workoutTitle
        val sessionTitle = if (presetTitle.isNullOrBlank()) {
            defaultWorkoutTitle(start)
        } else {
            presetTitle
        }
        val session = WorkoutSession(
            title = sessionTitle,
            startTimeMillis = start,
            durationSeconds = ((now - start) / TICK_MILLIS).coerceAtLeast(0L),
            totalVolumeKg = sets.calculateSessionVolume()
        )
        _uiState.update { it.copy(isSaving = true, finishError = null) }
        viewModelScope.launch {
            try {
                val sessionId = workoutRepository.saveWorkoutSession(session, sets)
                presetJob?.cancel()
                lastPresetRequest = null
                timerJob?.cancel()
                restJob?.cancel()
                _uiState.update { current ->
                    ActiveWorkoutUiState(
                        defaultRestSeconds = current.defaultRestSeconds,
                        personalRecords = current.personalRecords,
                        savedSessionId = sessionId
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Room reports failures as runtime exceptions (e.g. SQLiteException).
                _uiState.update { it.copy(isSaving = false, finishError = SAVE_FAILED_ERROR) }
            }
        }
    }

    /** Called by the screen after it has navigated away for [ActiveWorkoutUiState.savedSessionId]. */
    fun onWorkoutSavedHandled() {
        _uiState.update { it.copy(savedSessionId = null) }
    }

    // endregion

    companion object {
        /** Manual DI (Lesson 8): pulls the repositories from [FitLogApplication.container]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitLogApplication
                val container = application.container
                ActiveWorkoutViewModel(
                    exerciseRepository = container.exerciseRepository,
                    workoutRepository = container.workoutRepository,
                    userPreferencesRepository = container.userPreferencesRepository
                )
            }
        }
    }
}

private fun List<Exercise>.filterByName(query: String): List<Exercise> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return this
    return filter { it.name.contains(keyword, ignoreCase = true) }
}
