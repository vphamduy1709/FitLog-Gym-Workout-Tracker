package com.example.fitlog.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup

/**
 * ModalBottomSheet tạo Routine mẫu cá nhân ngay trên Trang chủ (OPT-02).
 * Người dùng đặt tên Routine, lọc/tìm kiếm bài tập từ Thư viện và tick chọn các bài yêu thích.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoutineSheet(
    state: RoutineCreatorState,
    onTitleChange: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMuscleGroupSelect: (MuscleGroup?) -> Unit,
    onToggleExercise: (Exercise) -> Unit,
    onRetryLoadExercises: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val selectedIds = state.selectedExercises.map { it.id }.toSet()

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tạo Routine mẫu cá nhân",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = { Text("Tên Routine *") },
                placeholder = { Text("VD: Ngực & Bụng yêu thích") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(HomeTestTags.ROUTINE_TITLE_INPUT)
            )

            OutlinedTextField(
                value = state.subtitle,
                onValueChange = onSubtitleChange,
                label = { Text("Mô tả ngắn (tùy chọn)") },
                placeholder = { Text("Để trống sẽ tự ghi theo nhóm cơ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(HomeTestTags.ROUTINE_SUBTITLE_INPUT)
            )

            Text(
                text = "Chọn bài tập (${state.selectedExercises.size} bài đã chọn)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            when {
                state.isLoadingExercises -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.loadError != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.loadError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = onRetryLoadExercises,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Thử lại")
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Tìm bài tập, dụng cụ...") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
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
                            onSearch = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(HomeTestTags.ROUTINE_SEARCH_INPUT)
                    )

                    RoutineMuscleFilterRow(
                        selectedMuscleGroup = state.selectedMuscleGroup,
                        onSelect = onMuscleGroupSelect
                    )

                    if (state.filteredExercises.isEmpty()) {
                        Text(
                            text = "Không tìm thấy bài tập phù hợp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 260.dp)
                        ) {
                            items(
                                items = state.filteredExercises,
                                key = { it.id }
                            ) { exercise ->
                                val isSelected = exercise.id in selectedIds
                                ListItem(
                                    headlineContent = { Text(exercise.name) },
                                    supportingContent = {
                                        Text("${exercise.muscleGroup.displayName} · ${exercise.equipment}")
                                    },
                                    trailingContent = {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null
                                        )
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { onToggleExercise(exercise) }
                                        .testTag(HomeTestTags.routineExerciseOption(exercise.id))
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            if (state.validationError != null) {
                Text(
                    text = state.validationError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .testTag(HomeTestTags.ROUTINE_VALIDATION_ERROR)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Hủy")
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(HomeTestTags.SAVE_ROUTINE_BUTTON)
                ) {
                    Text("Lưu Routine")
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Composable
private fun RoutineMuscleFilterRow(
    selectedMuscleGroup: MuscleGroup?,
    onSelect: (MuscleGroup?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "routine_filter_all") {
            val selected = selectedMuscleGroup == null
            FilterChip(
                selected = selected,
                onClick = { onSelect(null) },
                label = { Text("Tất cả") },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
        items(
            items = MuscleGroup.entries,
            key = { it.name }
        ) { group ->
            val selected = selectedMuscleGroup == group
            FilterChip(
                selected = selected,
                onClick = { onSelect(group) },
                label = { Text(group.displayName) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}
