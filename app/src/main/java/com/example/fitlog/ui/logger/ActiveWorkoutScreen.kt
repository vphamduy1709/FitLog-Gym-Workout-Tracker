package com.example.fitlog.ui.logger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.ui.logger.components.ExerciseCard
import com.example.fitlog.ui.logger.components.ExercisePickerSheet
import com.example.fitlog.ui.logger.components.LoggerTestTags
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateful entry point of the logger: owns the ViewModel and hoists all state
 * into the stateless [ActiveWorkoutContent].
 */
@Composable
fun ActiveWorkoutScreen(
    modifier: Modifier = Modifier,
    viewModel: ActiveWorkoutViewModel = viewModel(factory = ActiveWorkoutViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ActiveWorkoutContent(
        uiState = uiState,
        onAddExerciseClick = viewModel::openExercisePicker,
        onPickerQueryChange = viewModel::updatePickerQuery,
        onExerciseSelected = viewModel::addExercise,
        onPickerRetry = viewModel::retryLoadExercises,
        onPickerDismiss = viewModel::dismissExercisePicker,
        onAddSet = viewModel::addSet,
        onRemoveSet = viewModel::removeSet,
        onWeightChange = viewModel::updateWeight,
        onRepsChange = viewModel::updateReps,
        onSetCompletedChange = viewModel::toggleSetCompleted,
        modifier = modifier
    )
}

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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        WorkoutHeader(
            elapsedSeconds = uiState.elapsedSeconds,
            isStarted = uiState.isStarted
        )
        if (uiState.exercises.isEmpty()) {
            EmptyWorkout(onAddExerciseClick = onAddExerciseClick)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = uiState.exercises, key = { it.exerciseId }) { exercise ->
                    ExerciseCard(
                        exercise = exercise,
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
                            .testTag(LoggerTestTags.ADD_EXERCISE_BUTTON)
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Text(text = "Thêm bài tập", modifier = Modifier.padding(start = 8.dp))
                    }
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
private fun WorkoutHeader(elapsedSeconds: Long, isStarted: Boolean) {
    val elapsedText = formatElapsed(elapsedSeconds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Buổi tập",
            style = MaterialTheme.typography.headlineSmall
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
            modifier = Modifier.testTag(LoggerTestTags.ADD_EXERCISE_BUTTON)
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
        onSetCompletedChange = { _, _, _ -> }
    )
}
