package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.ui.logger.LoggedExercise
import com.example.fitlog.ui.logger.SetInput
import com.example.fitlog.ui.theme.FitlogTheme

/** Reusable card (Lesson 6) showing one exercise of the workout and its sets. */
@Composable
fun ExerciseCard(
    exercise: LoggedExercise,
    onAddSet: () -> Unit,
    onRemoveSet: (setId: Long) -> Unit,
    onWeightChange: (setId: Long, input: String) -> Unit,
    onRepsChange: (setId: Long, input: String) -> Unit,
    onCompletedChange: (setId: Long, isCompleted: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.testTag(LoggerTestTags.EXERCISE_CARD)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = exercise.exerciseName,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = exercise.muscleGroup.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            exercise.sets.forEachIndexed { index, set ->
                key(set.id) {
                    SetRow(
                        setNumber = index + 1,
                        set = set,
                        exerciseName = exercise.exerciseName,
                        onWeightChange = { onWeightChange(set.id, it) },
                        onRepsChange = { onRepsChange(set.id, it) },
                        onCompletedChange = { onCompletedChange(set.id, it) },
                        onRemove = { onRemoveSet(set.id) }
                    )
                }
            }
            TextButton(
                onClick = onAddSet,
                modifier = Modifier.testTag(LoggerTestTags.ADD_SET_BUTTON)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Text(text = "Thêm hiệp", modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExerciseCardPreview() {
    FitlogTheme {
        ExerciseCard(
            exercise = LoggedExercise(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                muscleGroup = MuscleGroup.CHEST,
                sets = listOf(
                    SetInput(id = 1L, weightText = "60", repsText = "10", isCompleted = true),
                    SetInput(id = 2L, weightText = "60", repsText = "8")
                )
            ),
            onAddSet = {},
            onRemoveSet = {},
            onWeightChange = { _, _ -> },
            onRepsChange = { _, _ -> },
            onCompletedChange = { _, _ -> },
            modifier = Modifier.padding(16.dp)
        )
    }
}
