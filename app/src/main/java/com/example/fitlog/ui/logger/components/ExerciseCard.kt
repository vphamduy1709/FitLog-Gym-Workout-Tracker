package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.ui.history.formatKg
import com.example.fitlog.ui.logger.LoggedExercise
import com.example.fitlog.ui.logger.SetInput
import com.example.fitlog.ui.theme.FitlogTheme

private val LoggerPrBadgeShape = RoundedCornerShape(8.dp)

/**
 * Tìm mức tạ nặng nhất của bài tập ngay trong buổi tập hiện tại (chỉ tính hiệp đã tick hoàn thành,
 * có Kg > 0 và Reps > 0) để hiển thị huy hiệu "PR mới" khi người dùng phá kỷ lục cũ (OPT-01).
 */
fun findCurrentBestCompletedWeightKg(sets: List<SetInput>): Double? {
    val completedWeights = sets
        .filter { set ->
            val reps = set.repsText.toIntOrNull() ?: 0
            set.isCompleted && reps > 0
        }
        .mapNotNull { set -> set.weightText.toDoubleOrNull() }
        .filter { weight -> weight > 0.0 }
    return completedWeights.maxOrNull()
}

/** Reusable card (Lesson 6) showing one exercise of the workout, its PR badge (OPT-01) and its sets. */
@Composable
fun ExerciseCard(
    exercise: LoggedExercise,
    onAddSet: () -> Unit,
    onRemoveSet: (setId: Long) -> Unit,
    onWeightChange: (setId: Long, input: String) -> Unit,
    onRepsChange: (setId: Long, input: String) -> Unit,
    onCompletedChange: (setId: Long, isCompleted: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    personalRecord: PersonalRecord? = null
) {
    val currentBestWeightKg = findCurrentBestCompletedWeightKg(exercise.sets)
    val isNewPersonalRecord = currentBestWeightKg != null &&
        (personalRecord == null || currentBestWeightKg > personalRecord.maxWeightKg)

    Card(modifier = modifier.testTag(LoggerTestTags.EXERCISE_CARD)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = exercise.muscleGroup.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when {
                    isNewPersonalRecord -> {
                        Spacer(modifier = Modifier.width(8.dp))
                        LoggerPersonalRecordChip(
                            label = "PR mới: ${formatKg(currentBestWeightKg)} kg",
                            modifier = Modifier.testTag(LoggerTestTags.NEW_PR_BADGE)
                        )
                    }

                    personalRecord != null -> {
                        Spacer(modifier = Modifier.width(8.dp))
                        LoggerPersonalRecordChip(
                            label = "PR: ${formatKg(personalRecord.maxWeightKg)} kg × ${personalRecord.repsAtMaxWeight}",
                            modifier = Modifier.testTag(LoggerTestTags.PR_BADGE)
                        )
                    }
                }
            }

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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(LoggerTestTags.ADD_SET_BUTTON)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Text(text = "Thêm hiệp", modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
private fun LoggerPersonalRecordChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = LoggerPrBadgeShape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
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
                    SetInput(id = 1L, weightText = "65", repsText = "8", isCompleted = true),
                    SetInput(id = 2L, weightText = "60", repsText = "8")
                )
            ),
            personalRecord = PersonalRecord(
                exerciseId = "bench_press",
                exerciseName = "Barbell Bench Press",
                maxWeightKg = 60.0,
                repsAtMaxWeight = 10,
                estimatedOneRepMaxKg = 80.0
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
