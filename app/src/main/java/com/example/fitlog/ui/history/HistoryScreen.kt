package com.example.fitlog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fitlog.ui.history.components.HistoryTestTags
import com.example.fitlog.ui.history.components.SessionSummaryCard
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateful entry point of the History tab: collects [HistoryViewModel.uiState] with the lifecycle
 * and hoists every event to the caller (Lesson 5: State Hoisting).
 */
@Composable
fun HistoryScreen(
    onSessionClick: (sessionId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(
        uiState = uiState,
        onSessionClick = onSessionClick,
        modifier = modifier
    )
}

/** Stateless History list: renders [uiState] only, so it is easy to preview and test. */
@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onSessionClick: (sessionId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Lịch sử tập luyện",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { heading() }
        )
        when (uiState) {
            HistoryUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.testTag(HistoryTestTags.LOADING))
            }

            HistoryUiState.Empty -> EmptyHistory()

            is HistoryUiState.Success -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag(HistoryTestTags.SESSION_LIST),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = uiState.sessions, key = { it.sessionId }) { summary ->
                    SessionSummaryCard(
                        summary = summary,
                        onClick = { onSessionClick(summary.sessionId) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(HistoryTestTags.EMPTY_STATE),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Chưa có buổi tập nào",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Hoàn thành một buổi tập ở tab Tập luyện, kết quả sẽ hiện ở đây.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Preview(showBackground = true, name = "Empty history")
@Composable
private fun HistoryEmptyPreview() {
    FitlogTheme {
        HistoryContent(uiState = HistoryUiState.Empty, onSessionClick = {})
    }
}

@Preview(showBackground = true, name = "History with sessions")
@Composable
private fun HistorySuccessPreview() {
    FitlogTheme {
        HistoryContent(
            uiState = HistoryUiState.Success(
                listOf(
                    SessionSummary(2L, "Leg Day", "13/12/2026 07:15", "1 giờ 5 phút", 4, 5250.0),
                    SessionSummary(1L, "Push Day", "12/12/2026 18:30", "45 phút", 3, 2400.0)
                )
            ),
            onSessionClick = {}
        )
    }
}
