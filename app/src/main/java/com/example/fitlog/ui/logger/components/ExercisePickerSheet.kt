package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.ui.logger.ExercisePickerState

/**
 * Bottom sheet for adding an exercise without leaving the logger screen,
 * so the workout state and the running timer are kept.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    state: ExercisePickerState,
    addedExerciseIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onExerciseSelected: (Exercise) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Chọn bài tập", style = MaterialTheme.typography.titleLarge)
            when (state) {
                ExercisePickerState.Hidden -> Unit
                ExercisePickerState.Loading -> PickerLoading()
                is ExercisePickerState.Error -> PickerError(message = state.message, onRetry = onRetry)
                is ExercisePickerState.Success -> PickerResults(
                    state = state,
                    addedExerciseIds = addedExerciseIds,
                    onQueryChange = onQueryChange,
                    onExerciseSelected = onExerciseSelected
                )
            }
        }
    }
}

@Composable
private fun PickerLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = "Đang tải danh sách bài tập" }
        )
    }
}

@Composable
private fun PickerError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp)
        ) { Text("Thử lại") }
    }
}

@Composable
private fun PickerResults(
    state: ExercisePickerState.Success,
    addedExerciseIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onExerciseSelected: (Exercise) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = state.query,
        onValueChange = onQueryChange,
        label = { Text("Tìm bài tập") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (state.query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Xóa từ khóa tìm kiếm"
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(LoggerTestTags.PICKER_SEARCH_INPUT)
    )
    if (state.results.isEmpty()) {
        Text(
            text = "Không tìm thấy bài tập phù hợp.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 24.dp)
        )
        return
    }
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(items = state.results, key = { it.id }) { exercise ->
            val isAdded = exercise.id in addedExerciseIds
            ListItem(
                headlineContent = { Text(exercise.name) },
                supportingContent = {
                    Text("${exercise.muscleGroup.displayName} · ${exercise.equipment}")
                },
                trailingContent = if (isAdded) {
                    { Icon(imageVector = Icons.Filled.Check, contentDescription = "Đã thêm") }
                } else {
                    null
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable(enabled = !isAdded) {
                        // Close the search keyboard so focus does not jump into a set input.
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onExerciseSelected(exercise)
                    }
                    .testTag(LoggerTestTags.PICKER_ITEM)
            )
            HorizontalDivider()
        }
    }
}
