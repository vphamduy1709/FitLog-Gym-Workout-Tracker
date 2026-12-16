package com.example.fitlog.ui.logger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.ui.home.PresetRoutine
import com.example.fitlog.ui.logger.components.ExerciseCard
import com.example.fitlog.ui.logger.components.ExercisePickerSheet
import com.example.fitlog.ui.logger.components.LoggerTestTags
import com.example.fitlog.ui.logger.components.RestDurationSelector
import com.example.fitlog.ui.logger.components.RestTimerBar
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateful entry point of the logger: owns the ViewModel and hoists all state
 * into the stateless [ActiveWorkoutContent].
 *
 * @param onWorkoutSaved called once after the workout has been saved (navigates to History).
 */
@Composable
fun ActiveWorkoutScreen(
    onWorkoutSaved: () -> Unit,
    modifier: Modifier = Modifier,
    pendingPreset: PresetRoutine? = null,
    onPresetConsumed: () -> Unit = {},
    viewModel: ActiveWorkoutViewModel = viewModel(factory = ActiveWorkoutViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnWorkoutSaved by rememberUpdatedState(onWorkoutSaved)
    val currentOnPresetConsumed by rememberUpdatedState(onPresetConsumed)

    // Nạp Preset Routine một lần khi người dùng bấm thẻ lịch tập mẫu từ Home (INT-01).
    LaunchedEffect(pendingPreset) {
        if (pendingPreset != null) {
            viewModel.startPresetRoutine(
                title = pendingPreset.title,
                exerciseIds = pendingPreset.exerciseIds
            )
            currentOnPresetConsumed()
        }
    }

    // One-shot navigation driven by state: navigate, then tell the ViewModel it was handled.
    LaunchedEffect(uiState.savedSessionId) {
        if (uiState.savedSessionId != null) {
            currentOnWorkoutSaved()
            viewModel.onWorkoutSavedHandled()
        }
    }

    ActiveWorkoutContent(
        uiState = uiState,
        onAddExerciseClick = viewModel::openExercisePicker,
        onPickerQueryChange = viewModel::updatePickerQuery,
        onExerciseSelected = viewModel::addExercise,
        onPickerRetry = viewModel::retryLoadExercises,
        onPickerDismiss = viewModel::dismissExercisePicker,
        onRetryLoadPreset = viewModel::retryLoadPreset,
        onAddSet = viewModel::addSet,
        onRemoveSet = viewModel::removeSet,
        onWeightChange = viewModel::updateWeight,
        onRepsChange = viewModel::updateReps,
        onSetCompletedChange = viewModel::toggleSetCompleted,
        onRestDurationSelect = viewModel::selectRestDuration,
        onAddRestTime = viewModel::addRestTime,
        onSkipRest = viewModel::skipRest,
        onFinishWorkout = viewModel::finishWorkout,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveWorkoutContent(
    uiState: ActiveWorkoutUiState,
    onAddExerciseClick: () -> Unit,
    onPickerQueryChange: (String) -> Unit,
    onExerciseSelected: (Exercise) -> Unit,
    onPickerRetry: () -> Unit,
    onPickerDismiss: () -> Unit,
    onAddSet: (exerciseId: String) -> Unit,
    onRemoveSet: (exerciseId: String, setId: Long) -> Unit,
    onWeightChange: (exerciseId: String, setId: Long, input: String) -> Unit,
    onRepsChange: (exerciseId: String, setId: Long, input: String) -> Unit,
    onSetCompletedChange: (exerciseId: String, setId: Long, isCompleted: Boolean) -> Unit,
    onRestDurationSelect: (seconds: Int) -> Unit,
    onAddRestTime: () -> Unit,
    onSkipRest: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryLoadPreset: () -> Unit = {}
) {
    // While typing, the rest-length chips and the bottom bar are hidden so the set inputs keep
    // enough room above the keyboard (e.g. in landscape). The rest timer keeps running.
    val isTyping = WindowInsets.isImeVisible
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        WorkoutHeader(
            title = uiState.workoutTitle ?: "Buổi tập",
            elapsedSeconds = uiState.elapsedSeconds,
            isStarted = uiState.isStarted
        )
        if (!isTyping) {
            RestDurationSelector(
                selectedSeconds = uiState.defaultRestSeconds,
                onSelect = onRestDurationSelect,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        when {
            uiState.isLoadingPreset -> {
                PresetLoadingState(
                    presetTitle = uiState.workoutTitle ?: "lịch tập mẫu"
                )
            }
            uiState.presetError != null && uiState.exercises.isEmpty() -> {
                PresetErrorState(
                    message = uiState.presetError,
                    onRetry = onRetryLoadPreset,
                    onAddExerciseClick = onAddExerciseClick
                )
            }
            uiState.exercises.isEmpty() -> {
                EmptyWorkout(onAddExerciseClick = onAddExerciseClick)
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.exercises, key = { it.exerciseId }) { exercise ->
                        ExerciseCard(
                            exercise = exercise,
                            personalRecord = uiState.personalRecords[exercise.exerciseId],
                            onAddSet = { onAddSet(exercise.exerciseId) },
                            onRemoveSet = { setId -> onRemoveSet(exercise.exerciseId, setId) },
                            onWeightChange = { setId, input ->
                                onWeightChange(exercise.exerciseId, setId, input)
                            },
                            onRepsChange = { setId, input ->
                                onRepsChange(exercise.exerciseId, setId, input)
                            },
                            onCompletedChange = { setId, isCompleted ->
                                onSetCompletedChange(exercise.exerciseId, setId, isCompleted)
                            }
                        )
                    }
                    item(key = "add_exercise") {
                        OutlinedButton(
                            onClick = onAddExerciseClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag(LoggerTestTags.ADD_EXERCISE_BUTTON)
                        ) {
                            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                            Text(text = "Thêm bài tập", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                if (!isTyping) {
                    WorkoutBottomBar(
                        uiState = uiState,
                        onAddRestTime = onAddRestTime,
                        onSkipRest = onSkipRest,
                        onFinishWorkout = onFinishWorkout
                    )
                }
            }
        }
    }

    if (uiState.picker != ExercisePickerState.Hidden) {
        val addedIds = remember(uiState.exercises) {
            uiState.exercises.map { it.exerciseId }.toSet()
        }
        ExercisePickerSheet(
            state = uiState.picker,
            addedExerciseIds = addedIds,
            onQueryChange = onPickerQueryChange,
            onExerciseSelected = onExerciseSelected,
            onRetry = onPickerRetry,
            onDismiss = onPickerDismiss
        )
    }
}

@Composable
private fun WorkoutHeader(
    title: String,
    elapsedSeconds: Long,
    isStarted: Boolean
) {
    val elapsedText = formatElapsed(elapsedSeconds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
                .testTag(LoggerTestTags.WORKOUT_TITLE)
        )
        Text(
            text = elapsedText,
            style = MaterialTheme.typography.headlineSmall,
            color = if (isStarted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .testTag(LoggerTestTags.ELAPSED_TIME)
                .clearAndSetSemantics { contentDescription = "Thời gian tập $elapsedText" }
        )
    }
}

/** Rest countdown (when running), validation/save error and the "finish workout" button. */
@Composable
private fun WorkoutBottomBar(
    uiState: ActiveWorkoutUiState,
    onAddRestTime: () -> Unit,
    onSkipRest: () -> Unit,
    onFinishWorkout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        uiState.restTimer?.let { restTimer ->
            RestTimerBar(
                restTimer = restTimer,
                onAddTime = onAddRestTime,
                onSkip = onSkipRest,
                modifier = Modifier.fillMaxWidth()
            )
        }
        uiState.finishError?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .testTag(LoggerTestTags.FINISH_ERROR)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Button(
            onClick = onFinishWorkout,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(LoggerTestTags.FINISH_WORKOUT_BUTTON)
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
                Text(text = "Đang lưu...", modifier = Modifier.padding(start = 8.dp))
            } else {
                Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null)
                Text(text = "Hoàn thành buổi tập", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun PresetLoadingState(presetTitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Text(
            text = "Đang nạp $presetTitle...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
private fun PresetErrorState(
    message: String,
    onRetry: () -> Unit,
    onAddExerciseClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(text = "Thử lại")
        }
        OutlinedButton(
            onClick = onAddExerciseClick,
            modifier = Modifier
                .padding(top = 8.dp)
                .heightIn(min = 48.dp)
                .testTag(LoggerTestTags.ADD_EXERCISE_BUTTON)
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
            Text(text = "Thêm bài tập thủ công", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun EmptyWorkout(onAddExerciseClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Chưa có bài tập nào",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Thêm bài tập để bắt đầu buổi tập. Đồng hồ sẽ chạy từ bài tập đầu tiên.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        Button(
            onClick = onAddExerciseClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(LoggerTestTags.ADD_EXERCISE_BUTTON)
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
            Text(text = "Thêm bài tập", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Preview(showBackground = true, name = "Empty workout")
@Composable
private fun ActiveWorkoutEmptyPreview() {
    FitlogTheme {
        ActiveWorkoutPreviewContent(ActiveWorkoutUiState())
    }
}

@Preview(showBackground = true, name = "Workout in progress")
@Composable
private fun ActiveWorkoutInProgressPreview() {
    FitlogTheme {
        ActiveWorkoutPreviewContent(
            ActiveWorkoutUiState(
                startTimeMillis = 0L,
                elapsedSeconds = 754L,
                exercises = listOf(
                    LoggedExercise(
                        exerciseId = "bench_press",
                        exerciseName = "Barbell Bench Press",
                        muscleGroup = MuscleGroup.CHEST,
                        sets = listOf(
                            SetInput(1L, "60", "10", isCompleted = true),
                            SetInput(2L, "60", "8")
                        )
                    ),
                    LoggedExercise(
                        exerciseId = "overhead_press",
                        exerciseName = "Overhead Press",
                        muscleGroup = MuscleGroup.SHOULDERS,
                        sets = listOf(SetInput(3L))
                    )
                )
            )
        )
    }
}

@Preview(showBackground = true, name = "Resting after a set")
@Composable
private fun ActiveWorkoutRestingPreview() {
    FitlogTheme {
        ActiveWorkoutPreviewContent(
            ActiveWorkoutUiState(
                startTimeMillis = 0L,
                elapsedSeconds = 1_260L,
                exercises = listOf(
                    LoggedExercise(
                        exerciseId = "barbell_squat",
                        exerciseName = "Barbell Back Squat",
                        muscleGroup = MuscleGroup.LEGS,
                        sets = listOf(
                            SetInput(1L, "80", "8", isCompleted = true),
                            SetInput(2L, "80", "8")
                        )
                    )
                ),
                defaultRestSeconds = 90,
                restTimer = RestTimerState(remainingSeconds = 62, totalSeconds = 90)
            )
        )
    }
}

@Composable
private fun ActiveWorkoutPreviewContent(uiState: ActiveWorkoutUiState) {
    ActiveWorkoutContent(
        uiState = uiState,
        onAddExerciseClick = {},
        onPickerQueryChange = {},
        onExerciseSelected = {},
        onPickerRetry = {},
        onPickerDismiss = {},
        onAddSet = {},
        onRemoveSet = { _, _ -> },
        onWeightChange = { _, _, _ -> },
        onRepsChange = { _, _, _ -> },
        onSetCompletedChange = { _, _, _ -> },
        onRestDurationSelect = {},
        onAddRestTime = {},
        onSkipRest = {},
        onFinishWorkout = {}
    )
}
