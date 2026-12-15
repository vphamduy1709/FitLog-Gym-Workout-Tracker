package com.example.fitlog.ui.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import com.example.fitlog.ui.theme.FitlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseDetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val benchPress = Exercise(
        id = "bench_press",
        name = "Barbell Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = "Barbell",
        instructions = listOf(
            "Nằm ngửa trên ghế phẳng, hai chân đặt vững trên sàn.",
            "Hạ thanh đòn xuống giữa ngực rồi đẩy thẳng lên."
        )
    )

    @Test
    fun exerciseDetailContent_success_displaysInfoStepsAndTriggersWatchVideo() {
        // Arrange
        var watchedExercise: Exercise? = null
        composeTestRule.setContent {
            FitlogTheme {
                ExerciseDetailContent(
                    uiState = ExerciseDetailUiState.Success(benchPress),
                    onBack = {},
                    onRetry = {},
                    onWatchVideo = { watchedExercise = it }
                )
            }
        }

        // Assert hero image, muscle group, equipment, and watch video button
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.HERO_IMAGE).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.MUSCLE_INFO).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.EQUIPMENT_INFO).assertIsDisplayed()
        composeTestRule.onNodeWithText("Ngực").assertIsDisplayed()
        composeTestRule.onNodeWithText("Barbell").assertIsDisplayed()

        // Act: click "Xem video hướng dẫn"
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.WATCH_VIDEO_BUTTON)
            .assertIsDisplayed()
            .performClick()

        // Assert callback receives the exercise
        assertEquals(benchPress, watchedExercise)

        // Scroll to numbered instructions and verify they are displayed
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.DETAIL_LIST)
            .performScrollToNode(hasTestTag(ExerciseDetailTestTags.instructionStep(2)))
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.instructionStep(1)).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.instructionStep(2)).assertIsDisplayed()
    }

    @Test
    fun exerciseDetailContent_emptyInstructions_showsFallbackMessage() {
        // Arrange
        val noInstructionsExercise = benchPress.copy(instructions = emptyList())
        composeTestRule.setContent {
            FitlogTheme {
                ExerciseDetailContent(
                    uiState = ExerciseDetailUiState.Success(noInstructionsExercise),
                    onBack = {},
                    onRetry = {},
                    onWatchVideo = {}
                )
            }
        }

        // Act & Assert
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.DETAIL_LIST)
            .performScrollToNode(hasTestTag(ExerciseDetailTestTags.EMPTY_INSTRUCTIONS))
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.EMPTY_INSTRUCTIONS).assertIsDisplayed()
    }

    @Test
    fun exerciseDetailContent_errorState_clicksRetryAndBack() {
        // Arrange
        var retried = false
        var backed = false
        composeTestRule.setContent {
            FitlogTheme {
                ExerciseDetailContent(
                    uiState = ExerciseDetailUiState.Error("Lỗi kết nối"),
                    onBack = { backed = true },
                    onRetry = { retried = true },
                    onWatchVideo = {}
                )
            }
        }

        // Act
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.RETRY_BUTTON).performClick()
        composeTestRule.onNodeWithTag(ExerciseDetailTestTags.BACK_BUTTON).performClick()

        // Assert
        assertTrue(retried)
        assertTrue(backed)
    }
}
