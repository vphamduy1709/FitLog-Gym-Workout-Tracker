package com.example.fitlog.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.data.model.PersonalRecord
import com.example.fitlog.ui.history.formatKg
import com.example.fitlog.ui.theme.FitlogTheme

object ExerciseDetailTestTags {
    const val BACK_BUTTON = "exercise_detail_back_button"
    const val DETAIL_LIST = "exercise_detail_list"
    const val HERO_IMAGE = "exercise_detail_hero_image"
    const val MUSCLE_INFO = "exercise_detail_muscle_info"
    const val EQUIPMENT_INFO = "exercise_detail_equipment_info"
    const val PERSONAL_RECORD_CARD = "exercise_detail_personal_record_card"
    const val WATCH_VIDEO_BUTTON = "exercise_detail_watch_video_button"
    const val EMPTY_INSTRUCTIONS = "exercise_detail_empty_instructions"
    const val LOADING_STATE = "exercise_detail_loading"
    const val NOT_FOUND_STATE = "exercise_detail_not_found"
    const val ERROR_STATE = "exercise_detail_error"
    const val RETRY_BUTTON = "exercise_detail_retry_button"

    fun instructionStep(stepNumber: Int): String = "exercise_detail_step_$stepNumber"
}

private val HeroImageShape = RoundedCornerShape(20.dp)
private val InfoCardShape = RoundedCornerShape(16.dp)
private val StepCardShape = RoundedCornerShape(14.dp)

/**
 * Stateful Exercise Detail screen (CAT-03).
 * Collects [ExerciseDetailViewModel.uiState] lifecycle-safely and triggers the YouTube
 * Implicit Intent from the UI layer so the ViewModel never holds a [android.content.Context].
 */
@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExerciseDetailViewModel = viewModel(factory = ExerciseDetailViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    ExerciseDetailContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::retry,
        onWatchVideo = { exercise -> context.openExerciseVideoOnYouTube(exercise.name) },
        modifier = modifier
    )
}

/**
 * Stateless Exercise Detail UI (State Hoisting - Lesson 5) for previews and UI testing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailContent(
    uiState: ExerciseDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onWatchVideo: (Exercise) -> Unit,
    modifier: Modifier = Modifier
) {
    val exerciseName = (uiState as? ExerciseDetailUiState.Success)?.exercise?.name

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = exerciseName ?: "Chi tiết bài tập",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag(ExerciseDetailTestTags.BACK_BUTTON)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại"
                    )
                }
            }
        )

        when (uiState) {
            ExerciseDetailUiState.Loading -> {
                ExerciseDetailLoadingState(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            ExerciseDetailUiState.NotFound -> {
                ExerciseDetailNotFoundState(
                    onBack = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            is ExerciseDetailUiState.Error -> {
                ExerciseDetailErrorState(
                    message = uiState.message,
                    onRetry = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            is ExerciseDetailUiState.Success -> {
                ExerciseDetailBody(
                    exercise = uiState.exercise,
                    personalRecord = uiState.personalRecord,
                    onWatchVideo = { onWatchVideo(uiState.exercise) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExerciseDetailBody(
    exercise: Exercise,
    personalRecord: PersonalRecord?,
    onWatchVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag(ExerciseDetailTestTags.DETAIL_LIST),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hero_image") {
            ExerciseHeroImage(
                imageUrl = exercise.imageUrl,
                exerciseName = exercise.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .aspectRatio(4f / 3f)
                    .testTag(ExerciseDetailTestTags.HERO_IMAGE)
            )
        }

        item(key = "header_metadata") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExerciseInfoTile(
                        icon = Icons.Filled.FitnessCenter,
                        label = "Nhóm cơ",
                        value = exercise.muscleGroup.displayName,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(ExerciseDetailTestTags.MUSCLE_INFO)
                    )
                    ExerciseInfoTile(
                        icon = Icons.Filled.Handyman,
                        label = "Dụng cụ",
                        value = exercise.equipment,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(ExerciseDetailTestTags.EQUIPMENT_INFO)
                    )
                }

                if (personalRecord != null) {
                    ExercisePersonalRecordCard(
                        personalRecord = personalRecord,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(ExerciseDetailTestTags.PERSONAL_RECORD_CARD)
                    )
                }
            }
        }

        item(key = "watch_video_cta") {
            Button(
                onClick = onWatchVideo,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag(ExerciseDetailTestTags.WATCH_VIDEO_BUTTON)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Xem video hướng dẫn",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        item(key = "instructions_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Các bước thực hiện",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                if (exercise.instructions.isNotEmpty()) {
                    Text(
                        text = "${exercise.instructions.size} bước",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (exercise.instructions.isEmpty()) {
            item(key = "empty_instructions") {
                Surface(
                    shape = StepCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(ExerciseDetailTestTags.EMPTY_INSTRUCTIONS)
                ) {
                    Text(
                        text = "Chưa có mô tả từng bước cho bài tập này. Bạn có thể bấm \"Xem video hướng dẫn\" ở trên để xem kỹ thuật trên YouTube.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = exercise.instructions,
                key = { index, _ -> "instruction_$index" }
            ) { index, step ->
                InstructionStepCard(
                    stepNumber = index + 1,
                    instruction = step,
                    modifier = Modifier.testTag(ExerciseDetailTestTags.instructionStep(index + 1))
                )
            }
        }
    }
}

@Composable
private fun ExerciseHeroImage(
    imageUrl: String,
    exerciseName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(imageUrl, context) {
        ImageRequest.Builder(context)
            .data(imageUrl.ifBlank { null })
            .crossfade(true)
            .build()
    }
    var isImageLoaded by remember(imageUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(HeroImageShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (!isImageLoaded) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(56.dp)
                )
                if (imageUrl.isBlank()) {
                    Text(
                        text = "Chưa có ảnh minh họa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AsyncImage(
            model = imageRequest,
            contentDescription = "Ảnh minh họa bài tập $exerciseName",
            contentScale = ContentScale.Crop,
            onLoading = { isImageLoaded = false },
            onSuccess = { isImageLoaded = true },
            onError = { isImageLoaded = false },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ExercisePersonalRecordCard(
    personalRecord: PersonalRecord,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = InfoCardShape,
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Kỷ lục cá nhân (PR)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
                Text(
                    text = "${formatKg(personalRecord.maxWeightKg)} kg × ${personalRecord.repsAtMaxWeight} reps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "1RM ước tính: ${formatKg(personalRecord.estimatedOneRepMaxKg)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ExerciseInfoTile(
    icon: ImageVector,
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = InfoCardShape,
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InstructionStepCard(
    stepNumber: Int,
    instruction: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = StepCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = instruction,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ExerciseDetailLoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(24.dp)
            .testTag(ExerciseDetailTestTags.LOADING_STATE),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Đang tải chi tiết bài tập...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExerciseDetailNotFoundState(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(24.dp)
            .testTag(ExerciseDetailTestTags.NOT_FOUND_STATE),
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
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "Không tìm thấy bài tập",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Bài tập này không tồn tại hoặc đã bị thay đổi trong thư viện.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Quay lại thư viện")
            }
        }
    }
}

@Composable
private fun ExerciseDetailErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(24.dp)
            .testTag(ExerciseDetailTestTags.ERROR_STATE),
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
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "Không thể tải chi tiết bài tập",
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
                    .testTag(ExerciseDetailTestTags.RETRY_BUTTON)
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

@Preview(showBackground = true, name = "Exercise Detail - Success")
@Composable
private fun ExerciseDetailSuccessPreview() {
    FitlogTheme {
        ExerciseDetailContent(
            uiState = ExerciseDetailUiState.Success(
                exercise = Exercise(
                    id = "bench_press",
                    name = "Barbell Bench Press",
                    muscleGroup = MuscleGroup.CHEST,
                    equipment = "Barbell",
                    instructions = listOf(
                        "Nằm ngửa trên ghế phẳng, hai chân đặt vững trên sàn và siết nhẹ bả vai.",
                        "Nắm thanh đòn rộng hơn vai một chút, nhấc thanh ra khỏi giá đỡ.",
                        "Hạ thanh đòn có kiểm soát xuống giữa ngực, giữ khuỷu tay mở khoảng 45 độ.",
                        "Đẩy thanh đòn thẳng lên vị trí ban đầu và thở ra đều."
                    )
                )
            ),
            onBack = {},
            onRetry = {},
            onWatchVideo = {}
        )
    }
}

@Preview(showBackground = true, name = "Exercise Detail - No Instructions")
@Composable
private fun ExerciseDetailEmptyInstructionsPreview() {
    FitlogTheme {
        ExerciseDetailContent(
            uiState = ExerciseDetailUiState.Success(
                exercise = Exercise(
                    id = "plank",
                    name = "Forearm Plank",
                    muscleGroup = MuscleGroup.CORE,
                    equipment = "Bodyweight",
                    instructions = emptyList()
                )
            ),
            onBack = {},
            onRetry = {},
            onWatchVideo = {}
        )
    }
}

@Preview(showBackground = true, name = "Exercise Detail - Loading")
@Composable
private fun ExerciseDetailLoadingPreview() {
    FitlogTheme {
        ExerciseDetailContent(
            uiState = ExerciseDetailUiState.Loading,
            onBack = {},
            onRetry = {},
            onWatchVideo = {}
        )
    }
}

@Preview(showBackground = true, name = "Exercise Detail - Error")
@Composable
private fun ExerciseDetailErrorPreview() {
    FitlogTheme {
        ExerciseDetailContent(
            uiState = ExerciseDetailUiState.Error(
                message = "Không thể kết nối máy chủ. Vui lòng kiểm tra Wi-Fi và thử lại."
            ),
            onBack = {},
            onRetry = {},
            onWatchVideo = {}
        )
    }
}
