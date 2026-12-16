package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.ui.logger.SetInput
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateless row for one set (Lesson 5 - State Hoisting): every value comes in as a parameter
 * and every change goes out through a callback.
 */
@Composable
fun SetRow(
    setNumber: Int,
    set: SetInput,
    exerciseName: String,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val background = if (set.isCompleted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(8.dp))
            .padding(vertical = 4.dp)
            .testTag(LoggerTestTags.SET_ROW),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$setNumber",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .width(32.dp)
                .padding(start = 8.dp)
                .semantics { contentDescription = "Hiệp $setNumber" }
        )
        OutlinedTextField(
            value = set.weightText,
            onValueChange = onWeightChange,
            label = { Text("Kg") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(LoggerTestTags.SET_WEIGHT_INPUT)
        )
        OutlinedTextField(
            value = set.repsText,
            onValueChange = onRepsChange,
            label = { Text("Reps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(LoggerTestTags.SET_REPS_INPUT)
        )
        // Checkbox and IconButton both reserve a 48dp minimum touch target (Lesson 4).
        Checkbox(
            checked = set.isCompleted,
            onCheckedChange = onCompletedChange,
            modifier = Modifier
                .testTag(LoggerTestTags.SET_COMPLETED_CHECKBOX)
                .semantics {
                    contentDescription = "Hoàn thành hiệp $setNumber – $exerciseName"
                }
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag(LoggerTestTags.SET_REMOVE_BUTTON)
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Xóa hiệp $setNumber – $exerciseName"
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SetRowPreview() {
    FitlogTheme {
        SetRow(
            setNumber = 1,
            set = SetInput(id = 1L, weightText = "60", repsText = "10", isCompleted = true),
            exerciseName = "Barbell Bench Press",
            onWeightChange = {},
            onRepsChange = {},
            onCompletedChange = {},
            onRemove = {}
        )
    }
}
