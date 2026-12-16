package com.example.fitlog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.data.model.WorkoutSet
import com.example.fitlog.ui.history.components.HistoryTestTags
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateful entry point of the session detail screen. Leaves the screen once the session
 * no longer exists (after a delete), and starts the share Intent from the UI layer
 * so the ViewModel never holds a `Context`.
 */
@Composable
fun SessionDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SessionDetailViewModel = viewModel(factory = SessionDetailViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Plain UI state, hoisted here so SessionDetailContent stays stateless; survives rotation.
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val isNotFound = uiState == SessionDetailUiState.NotFound
    LaunchedEffect(isNotFound) {
        if (isNotFound) onBack()
    }

    SessionDetailContent(
        uiState = uiState,
        showDeleteDialog = showDeleteDialog,
        onBack = onBack,
        onShare = { detail -> context.shareWorkoutSummary(subject = detail.title, text = detail.shareText) },
        onDeleteClick = { showDeleteDialog = true },
        onDeleteConfirm = {
            showDeleteDialog = false
            viewModel.deleteSession()
        },
        onDeleteDismiss = { showDeleteDialog = false },
        modifier = modifier
    )
}

/** Stateless session detail: every event goes up through the lambdas (Lesson 5: State Hoisting). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailContent(
    uiState: SessionDetailUiState,
    showDeleteDialog: Boolean,
    onBack: () -> Unit,
    onShare: (SessionDetail) -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val success = uiState as? SessionDetailUiState.Success
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = success?.detail?.title ?: "Chi tiết buổi tập",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại"
                    )
                }
            },
            actions = {
                if (success != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        enabled = !success.isDeleting,
                        modifier = Modifier.testTag(HistoryTestTags.DELETE_BUTTON)
                    ) {
                        Icon(imageVector = Icons.Filled.Delete, contentDescription = "Xóa buổi tập")
                    }
                }
            }
        )

        when (uiState) {
            SessionDetailUiState.Loading, SessionDetailUiState.NotFound -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is SessionDetailUiState.Success -> SessionDetailList(
                state = uiState,
                onShare = { onShare(uiState.detail) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showDeleteDialog && success != null) {
        AlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text("Xóa buổi tập?") },
            text = { Text("\"${success.detail.title}\" và toàn bộ các hiệp sẽ bị xóa vĩnh viễn.") },
            confirmButton = {
                TextButton(
                    onClick = onDeleteConfirm,
                    modifier = Modifier.testTag(HistoryTestTags.DELETE_CONFIRM_BUTTON)
                ) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteDismiss) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun SessionDetailList(
    state: SessionDetailUiState.Success,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val detail = state.detail
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag(HistoryTestTags.DETAIL_LIST),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "summary") {
            SessionHeader(
                detail = detail,
                errorMessage = state.errorMessage,
                onShare = onShare
            )
        }
        items(items = detail.exercises, key = { it.exerciseId }) { exercise ->
            ExerciseSetsCard(
                exercise = exercise,
                personalRecord = detail.personalRecords[exercise.exerciseId]
            )
        }
    }
}

@Composable
private fun SessionHeader(
    detail: SessionDetail,
    errorMessage: String?,
    onShare: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = detail.dateText,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = "Thời lượng: ${detail.durationText}", style = MaterialTheme.typography.bodyLarge)
        Text(
            text = "Tổng Volume: ${formatKg(detail.totalVolumeKg)} kg",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Button(
            onClick = onShare,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .heightIn(min = 48.dp)
                .testTag(HistoryTestTags.SHARE_BUTTON)
        ) {
            Icon(imageVector = Icons.Filled.Share, contentDescription = null)
            Text(text = "Chia sẻ kết quả", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ExerciseSetsCard(
    exercise: ExerciseSets,
    personalRecord: PersonalRecord? = null
) {
    val hasRecordInSession = personalRecord != null &&
        exercise.sets.any { set ->
            set.isCompleted && set.weightKg > 0.0 && set.weightKg >= personalRecord.maxWeightKg
        }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (hasRecordInSession) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag(HistoryTestTags.prBadge(exercise.exerciseId))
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
                                text = "PR: ${formatKg(personalRecord.maxWeightKg)} kg",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            exercise.sets.forEach { set ->
                val isRecordSet = personalRecord != null &&
                    set.isCompleted &&
                    set.weightKg > 0.0 &&
                    set.weightKg >= personalRecord.maxWeightKg

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Set ${set.setNumber}", style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isRecordSet) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Kỷ lục cá nhân",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = set.formatWeightAndReps(),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isRecordSet) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Session detail")
@Composable
private fun SessionDetailPreview() {
    val sets = listOf(
        WorkoutSet(1L, 1L, "bench_press", "Barbell Bench Press", 1, 60.0, 10, true),
        WorkoutSet(2L, 1L, "bench_press", "Barbell Bench Press", 2, 62.5, 8, true),
        WorkoutSet(3L, 1L, "push_up", "Push Up", 1, 0.0, 20, true)
    )
    FitlogTheme {
        SessionDetailContent(
            uiState = SessionDetailUiState.Success(
                SessionDetail(
                    sessionId = 1L,
                    title = "Push Day",
                    dateText = "12/12/2026 18:30",
                    durationText = "45 phút",
                    totalVolumeKg = 1100.0,
                    exercises = sets.groupByExercise(),
                    shareText = ""
                )
            ),
            showDeleteDialog = false,
            onBack = {},
            onShare = {},
            onDeleteClick = {},
            onDeleteConfirm = {},
            onDeleteDismiss = {}
        )
    }
}

@Preview(showBackground = true, name = "Loading")
@Composable
private fun SessionDetailLoadingPreview() {
    FitlogTheme {
        SessionDetailContent(
            uiState = SessionDetailUiState.Loading,
            showDeleteDialog = false,
            onBack = {},
            onShare = {},
            onDeleteClick = {},
            onDeleteConfirm = {},
            onDeleteDismiss = {}
        )
    }
}
