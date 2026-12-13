package com.example.fitlog.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fitlog.ui.history.components.HistoryTestTags
import com.example.fitlog.ui.theme.FitlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val pushDay = SessionSummary(
        sessionId = 7L,
        title = "Push Day",
        dateText = "12/12/2026 18:30",
        durationText = "45 phút",
        exerciseCount = 3,
        totalVolumeKg = 2_400.0
    )

    @Test
    fun historyContent_noSessions_showsEmptyState() {
        // Arrange
        composeTestRule.setContent {
            FitlogTheme {
                HistoryContent(uiState = HistoryUiState.Empty, onSessionClick = {})
            }
        }

        // Act (nothing to do: the empty list is the input)

        // Assert
        composeTestRule.onNodeWithTag(HistoryTestTags.EMPTY_STATE).assertIsDisplayed()
        composeTestRule.onNodeWithText("Chưa có buổi tập nào").assertIsDisplayed()
    }

    @Test
    fun historyContent_clickSessionCard_reportsItsSessionId() {
        // Arrange
        var clickedId: Long? = null
        composeTestRule.setContent {
            FitlogTheme {
                HistoryContent(
                    uiState = HistoryUiState.Success(listOf(pushDay)),
                    onSessionClick = { clickedId = it }
                )
            }
        }

        // Act
        composeTestRule.onNodeWithTag(HistoryTestTags.sessionCard(pushDay.sessionId)).performClick()

        // Assert
        assertEquals(pushDay.sessionId, clickedId)
    }

    @Test
    fun sessionDetailContent_confirmDelete_callsOnDeleteConfirm() {
        // Arrange
        var confirmed = false
        val detail = SessionDetail(
            sessionId = 7L,
            title = "Push Day",
            dateText = "12/12/2026 18:30",
            durationText = "45 phút",
            totalVolumeKg = 2_400.0,
            exercises = emptyList(),
            shareText = "FitLog - Push Day"
        )
        composeTestRule.setContent {
            FitlogTheme {
                SessionDetailContent(
                    uiState = SessionDetailUiState.Success(detail),
                    showDeleteDialog = true,
                    onBack = {},
                    onShare = {},
                    onDeleteClick = {},
                    onDeleteConfirm = { confirmed = true },
                    onDeleteDismiss = {}
                )
            }
        }

        // Act
        composeTestRule.onNodeWithTag(HistoryTestTags.DELETE_CONFIRM_BUTTON).performClick()

        // Assert
        assertTrue(confirmed)
    }
}
