package com.example.fitlog.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.ui.theme.FitlogTheme

object CatalogTestTags {
    const val SEARCH_FIELD = "catalog_search_field"
    const val LAYOUT_TOGGLE = "catalog_layout_toggle"
    const val EXERCISE_LIST = "catalog_exercise_list"
    const val EXERCISE_GRID = "catalog_exercise_grid"
    const val RETRY_BUTTON = "catalog_retry_button"
    const val CLEAR_FILTERS_BUTTON = "catalog_clear_filters_button"
    const val CHIP_ALL = "catalog_chip_all"

    fun muscleChip(muscleGroup: MuscleGroup): String = "catalog_chip_${muscleGroup.name}"
}

private val SearchFieldShape = RoundedCornerShape(16.dp)
private val GridMinCellSize = 160.dp

/**
 * Stateful Exercise Catalog screen (CAT-02).
 * Collects [CatalogViewModel.uiState] lifecycle-safely and delegates rendering to [CatalogContent].
 */
@Composable
fun CatalogScreen(
    modifier: Modifier = Modifier,
    onExerciseClick: (Exercise) -> Unit = {},
    viewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CatalogContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onMuscleGroupSelected = viewModel::onMuscleGroupSelected,
        onClearFilters = viewModel::onClearFilters,
        onToggleLayout = viewModel::onToggleLayout,
        onRetry = viewModel::retry,
        onExerciseClick = onExerciseClick,
        modifier = modifier
    )
}

/**
 * Stateless Exercise Catalog UI (State Hoisting - Lesson 5) for previews and UI testing.
 */
@Composable
fun CatalogContent(
    uiState: CatalogUiState,
    onSearchQueryChange: (String) -> Unit,
    onMuscleGroupSelected: (MuscleGroup?) -> Unit,
    onClearFilters: () -> Unit,
    onToggleLayout: () -> Unit,
    onRetry: () -> Unit,
    onExerciseClick: (Exercise) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        CatalogHeader(
            uiState = uiState,
            onToggleLayout = onToggleLayout
        )

        when (uiState) {
            is CatalogUiState.Loading -> {
                CatalogLoadingState(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            is CatalogUiState.Error -> {
                CatalogErrorState(
                    message = uiState.message,
                    onRetry = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            is CatalogUiState.Success -> {
                CatalogSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                MuscleGroupFilterRow(
                    selectedMuscleGroup = uiState.selectedMuscleGroup,
                    onMuscleGroupSelected = onMuscleGroupSelected,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (uiState.exercises.isEmpty()) {
                    CatalogEmptyState(
                        hasActiveFilter = uiState.hasActiveFilter,
                        onClearFilters = onClearFilters,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else if (uiState.isGridLayout) {
                    ExerciseGrid(
                        exercises = uiState.exercises,
                        personalRecords = uiState.personalRecords,
                        onExerciseClick = onExerciseClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    ExerciseList(
                        exercises = uiState.exercises,
                        personalRecords = uiState.personalRecords,
                        onExerciseClick = onExerciseClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogHeader(
    uiState: CatalogUiState,
    onToggleLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Thư viện bài tập",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            if (uiState is CatalogUiState.Success) {
                val countLabel = if (uiState.hasActiveFilter) {
                    "${uiState.exercises.size} / ${uiState.totalCount} bài tập"
                } else {
                    "${uiState.totalCount} bài tập"
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState is CatalogUiState.Success) {
            IconButton(
                onClick = onToggleLayout,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(CatalogTestTags.LAYOUT_TOGGLE)
            ) {
                Icon(
                    imageVector = if (uiState.isGridLayout) {
                        Icons.AutoMirrored.Filled.ViewList
                    } else {
                        Icons.Filled.GridView
                    },
                    contentDescription = if (uiState.isGridLayout) {
                        "Chuyển sang dạng danh sách"
                    } else {
                        "Chuyển sang dạng lưới"
                    }
                )
            }
        }
    }
}

@Composable
private fun CatalogSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.testTag(CatalogTestTags.SEARCH_FIELD),
        placeholder = { Text("Tìm bài tập, dụng cụ...") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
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
        shape = SearchFieldShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
    )
}

@Composable
private fun MuscleGroupFilterRow(
    selectedMuscleGroup: MuscleGroup?,
    onMuscleGroupSelected: (MuscleGroup?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "all", contentType = "filter_chip") {
            val selected = selectedMuscleGroup == null
            FilterChip(
                selected = selected,
                onClick = { onMuscleGroupSelected(null) },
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
                },
                modifier = Modifier.testTag(CatalogTestTags.CHIP_ALL)
            )
        }

        items(
            items = MuscleGroup.entries,
            key = { it.name },
            contentType = { "filter_chip" }
        ) { muscleGroup ->
            val selected = selectedMuscleGroup == muscleGroup
            FilterChip(
                selected = selected,
                onClick = { onMuscleGroupSelected(muscleGroup) },
                label = { Text(muscleGroup.displayName) },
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
                },
                modifier = Modifier.testTag(CatalogTestTags.muscleChip(muscleGroup))
            )
        }
    }
}

@Composable
private fun ExerciseList(
    exercises: List<Exercise>,
    personalRecords: Map<String, PersonalRecord>,
    onExerciseClick: (Exercise) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag(CatalogTestTags.EXERCISE_LIST),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = exercises,
            key = { it.id },
            contentType = { "exercise_list_item" }
        ) { exercise ->
            ExerciseListCard(
                exercise = exercise,
                personalRecord = personalRecords[exercise.id],
                onClick = { onExerciseClick(exercise) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun ExerciseGrid(
    exercises: List<Exercise>,
    personalRecords: Map<String, PersonalRecord>,
    onExerciseClick: (Exercise) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridMinCellSize),
        modifier = modifier.testTag(CatalogTestTags.EXERCISE_GRID),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = exercises,
            key = { it.id },
            contentType = { "exercise_grid_item" }
        ) { exercise ->
            ExerciseGridCard(
                exercise = exercise,
                personalRecord = personalRecords[exercise.id],
                onClick = { onExerciseClick(exercise) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun CatalogLoadingState(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Đang tải thư viện bài tập...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CatalogErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Không thể tải dữ liệu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(CatalogTestTags.RETRY_BUTTON)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Thử lại")
            }
        }
    }
}

@Composable
private fun CatalogEmptyState(
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (hasActiveFilter) {
                    "Không tìm thấy bài tập phù hợp"
                } else {
                    "Chưa có bài tập nào"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (hasActiveFilter) {
                Text(
                    text = "Thử đổi từ khóa tìm kiếm hoặc chọn nhóm cơ khác.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = onClearFilters,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(CatalogTestTags.CLEAR_FILTERS_BUTTON)
                ) {
                    Text("Xóa bộ lọc")
                }
            }
        }
    }
}

private val previewExercises = listOf(
    Exercise(
        id = "bench_press",
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Barbell"
    ),
    Exercise(
        id = "incline_dumbbell_press",
        name = "Incline Dumbbell Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Dumbbell"
    ),
    Exercise(
        id = "barbell_squat",
        name = "Barbell Back Squat",
        muscleGroup = MuscleGroup.LEGS,
        equipment = "Barbell"
    ),
    Exercise(
        id = "plank",
        name = "Forearm Plank",
        muscleGroup = MuscleGroup.CORE,
        equipment = "Bodyweight"
    )
)

@Preview(showBackground = true)
@Composable
private fun CatalogListPreview() {
    FitlogTheme {
        Surface {
            CatalogContent(
                uiState = CatalogUiState.Success(
                    exercises = previewExercises,
                    totalCount = previewExercises.size,
                    isGridLayout = false
                ),
                onSearchQueryChange = {},
                onMuscleGroupSelected = {},
                onClearFilters = {},
                onToggleLayout = {},
                onRetry = {},
                onExerciseClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogGridPreview() {
    FitlogTheme {
        Surface {
            CatalogContent(
                uiState = CatalogUiState.Success(
                    exercises = previewExercises,
                    totalCount = previewExercises.size,
                    selectedMuscleGroup = MuscleGroup.CHEST,
                    isGridLayout = true
                ),
                onSearchQueryChange = {},
                onMuscleGroupSelected = {},
                onClearFilters = {},
                onToggleLayout = {},
                onRetry = {},
                onExerciseClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogErrorPreview() {
    FitlogTheme {
        Surface {
            CatalogContent(
                uiState = CatalogUiState.Error(
                    message = "Không thể kết nối máy chủ. Vui lòng thử lại."
                ),
                onSearchQueryChange = {},
                onMuscleGroupSelected = {},
                onClearFilters = {},
                onToggleLayout = {},
                onRetry = {},
                onExerciseClick = {}
            )
        }
    }
}
