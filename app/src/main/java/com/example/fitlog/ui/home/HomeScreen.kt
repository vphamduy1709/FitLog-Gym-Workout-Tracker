package com.example.fitlog.ui.home

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.ui.theme.FitlogTheme

object HomeTestTags {
    const val WEEKLY_STATS_CARD = "home_weekly_stats_card"
    const val START_EMPTY_WORKOUT_BUTTON = "home_start_empty_workout_button"
    const val DARK_MODE_TOGGLE_BUTTON = "home_dark_mode_toggle_button"
    const val APPEARANCE_CARD = "home_appearance_card"
    const val DYNAMIC_COLOR_SWITCH = "home_dynamic_color_switch"
    const val CREATE_ROUTINE_BUTTON = "home_create_routine_button"
    const val ROUTINE_TITLE_INPUT = "home_routine_title_input"
    const val ROUTINE_SUBTITLE_INPUT = "home_routine_subtitle_input"
    const val ROUTINE_SEARCH_INPUT = "home_routine_search_input"
    const val ROUTINE_VALIDATION_ERROR = "home_routine_validation_error"
    const val SAVE_ROUTINE_BUTTON = "home_save_routine_button"

    fun presetCard(presetId: String): String = "home_preset_card_$presetId"
    fun deleteRoutineButton(routineId: String): String = "home_delete_routine_$routineId"
    fun themeModeChip(mode: ThemeMode): String = "home_theme_chip_${mode.name}"
    fun routineExerciseOption(exerciseId: String): String = "home_routine_exercise_$exerciseId"
}

/**
 * Màn hình Trang chủ (HOME-01, OPT-02, OPT-03 — Stateful Composable).
 * Thu thập [HomeViewModel.uiState] theo lifecycle và truyền xuống [HomeContent] (Lesson 5: State Hoisting).
 */
@Composable
fun HomeScreen(
    onStartEmptyWorkout: () -> Unit,
    onStartPresetRoutine: (PresetRoutine) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkActive = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    HomeContent(
        uiState = uiState,
        onStartEmptyWorkout = onStartEmptyWorkout,
        onStartPresetRoutine = onStartPresetRoutine,
        isDarkThemeActive = isDarkActive,
        onToggleDarkTheme = { viewModel.toggleDarkTheme(isDarkActive) },
        onThemeModeSelect = viewModel::selectThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onCreateRoutineClick = viewModel::openCreateRoutineSheet,
        onDeleteCustomRoutine = viewModel::deleteCustomRoutine,
        onRoutineTitleChange = viewModel::updateRoutineTitle,
        onRoutineSubtitleChange = viewModel::updateRoutineSubtitle,
        onRoutineSearchQueryChange = viewModel::updateRoutineSearchQuery,
        onRoutineMuscleGroupSelect = viewModel::selectRoutineMuscleGroup,
        onToggleRoutineExercise = viewModel::toggleRoutineExercise,
        onRetryLoadRoutineExercises = viewModel::retryLoadRoutineExercises,
        onSaveCustomRoutine = viewModel::saveCustomRoutine,
        onDismissCreateRoutine = viewModel::dismissCreateRoutineSheet,
        modifier = modifier
    )
}

/**
 * Giao diện Trang chủ không giữ state riêng (Stateless), dễ dùng cho `@Preview` và UI Test.
 */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onStartEmptyWorkout: () -> Unit,
    onStartPresetRoutine: (PresetRoutine) -> Unit,
    modifier: Modifier = Modifier,
    isDarkThemeActive: Boolean = false,
    onToggleDarkTheme: () -> Unit = {},
    onThemeModeSelect: (ThemeMode) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onCreateRoutineClick: () -> Unit = {},
    onDeleteCustomRoutine: (String) -> Unit = {},
    onRoutineTitleChange: (String) -> Unit = {},
    onRoutineSubtitleChange: (String) -> Unit = {},
    onRoutineSearchQueryChange: (String) -> Unit = {},
    onRoutineMuscleGroupSelect: (MuscleGroup?) -> Unit = {},
    onToggleRoutineExercise: (Exercise) -> Unit = {},
    onRetryLoadRoutineExercises: () -> Unit = {},
    onSaveCustomRoutine: () -> Unit = {},
    onDismissCreateRoutine: () -> Unit = {}
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            HomeHeader(
                isDarkThemeActive = isDarkThemeActive,
                onToggleDarkTheme = onToggleDarkTheme
            )
        }

        item(key = "weekly_stats") {
            WeeklyStatsCard(stats = uiState.weeklyStats)
        }

        item(key = "appearance_settings") {
            AppearanceCard(
                themeMode = uiState.themeMode,
                dynamicColor = uiState.dynamicColor,
                onThemeModeSelect = onThemeModeSelect,
                onDynamicColorChange = onDynamicColorChange
            )
        }

        item(key = "quick_start") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bắt đầu nhanh",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                Button(
                    onClick = onStartEmptyWorkout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag(HomeTestTags.START_EMPTY_WORKOUT_BUTTON)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Bắt đầu buổi tập trống")
                }
            }
        }

        item(key = "custom_routines_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Routine mẫu cá nhân",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                OutlinedButton(
                    onClick = onCreateRoutineClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(HomeTestTags.CREATE_ROUTINE_BUTTON)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Tạo Routine")
                }
            }
        }

        if (uiState.customRoutines.isEmpty()) {
            item(key = "custom_routines_empty") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chưa có Routine cá nhân. Bấm \"Tạo Routine\" để lưu danh sách bài tập yêu thích của riêng bạn.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(
                items = uiState.customRoutines,
                key = { it.id }
            ) { routine ->
                PresetRoutineCard(
                    routine = routine,
                    onClick = { onStartPresetRoutine(routine) },
                    onDelete = { onDeleteCustomRoutine(routine.id) }
                )
            }
        }

        item(key = "preset_routines_header") {
            Text(
                text = "Lịch tập mẫu có sẵn (Preset Routines)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
        }

        items(
            items = uiState.presetRoutines,
            key = { it.id }
        ) { routine ->
            PresetRoutineCard(
                routine = routine,
                onClick = { onStartPresetRoutine(routine) }
            )
        }
    }

    if (uiState.routineCreator.isOpen) {
        CreateRoutineSheet(
            state = uiState.routineCreator,
            onTitleChange = onRoutineTitleChange,
            onSubtitleChange = onRoutineSubtitleChange,
            onSearchQueryChange = onRoutineSearchQueryChange,
            onMuscleGroupSelect = onRoutineMuscleGroupSelect,
            onToggleExercise = onToggleRoutineExercise,
            onRetryLoadExercises = onRetryLoadRoutineExercises,
            onSave = onSaveCustomRoutine,
            onDismiss = onDismissCreateRoutine
        )
    }
}

@Composable
private fun HomeHeader(
    isDarkThemeActive: Boolean,
    onToggleDarkTheme: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "FitLog",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Theo dõi tiến độ và bắt đầu buổi tập hôm nay",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(
            onClick = onToggleDarkTheme,
            modifier = Modifier
                .size(48.dp)
                .testTag(HomeTestTags.DARK_MODE_TOGGLE_BUTTON)
        ) {
            Icon(
                imageVector = if (isDarkThemeActive) {
                    Icons.Filled.LightMode
                } else {
                    Icons.Filled.DarkMode
                },
                contentDescription = if (isDarkThemeActive) {
                    "Chuyển sang giao diện sáng"
                } else {
                    "Chuyển sang giao diện tối"
                },
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AppearanceCard(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(HomeTestTags.APPEARANCE_CARD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Giao diện Sáng / Tối & Material 3",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onThemeModeSelect(mode) },
                        label = { Text(mode.displayName) },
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
                        modifier = Modifier.testTag(HomeTestTags.themeModeChip(mode))
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Dynamic Color (Material 3)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (supportsDynamicColor) {
                            "Đồng bộ màu ứng dụng theo hình nền Android 12+"
                        } else {
                            "Tự bật khi chạy trên Android 12+ (hiện dùng bảng màu FitLog)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    modifier = Modifier
                        .semantics {
                            contentDescription = "Bật tắt Dynamic Color Material 3"
                        }
                        .testTag(HomeTestTags.DYNAMIC_COLOR_SWITCH)
                )
            }
        }
    }
}

@Composable
private fun WeeklyStatsCard(
    stats: WeeklyStats,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(HomeTestTags.WEEKLY_STATS_CARD),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Thống kê tuần này",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "7 ngày gần đây",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WeeklyStatColumn(
                    value = stats.sessionCount.toString(),
                    label = "Buổi tập",
                    modifier = Modifier.weight(1f)
                )
                WeeklyStatColumn(
                    value = "${formatVolumeKg(stats.totalVolumeKg)} kg",
                    label = "Tổng Volume",
                    modifier = Modifier.weight(1f)
                )
                WeeklyStatColumn(
                    value = stats.totalSets.toString(),
                    label = "Tổng hiệp",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeeklyStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun PresetRoutineCard(
    routine: PresetRoutine,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    val cardModifier = if (onDelete == null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {}
            .testTag(HomeTestTags.presetCard(routine.id))
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(HomeTestTags.presetCard(routine.id))
    }

    Card(
        onClick = onClick,
        modifier = cardModifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (routine.isCustom) {
                    Icons.Filled.Bookmark
                } else {
                    Icons.Filled.FitnessCenter
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = routine.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${routine.exerciseNames.size} bài tập • ${routine.exerciseNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(HomeTestTags.deleteRoutineButton(routine.id))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Xóa lịch tập ${routine.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    FitlogTheme {
        HomeContent(
            uiState = HomeUiState(
                weeklyStats = WeeklyStats(
                    sessionCount = 3,
                    totalVolumeKg = 7250.0,
                    totalSets = 24
                ),
                customRoutines = listOf(
                    PresetRoutine(
                        id = "custom_1",
                        title = "Ngực & Bụng",
                        subtitle = "Ngực - Bụng",
                        exerciseIds = listOf("Barbell_Bench_Press_-_Medium_Grip", "Plank"),
                        exerciseNames = listOf("Barbell Bench Press", "Plank"),
                        isCustom = true
                    )
                )
            ),
            onStartEmptyWorkout = {},
            onStartPresetRoutine = {}
        )
    }
}
