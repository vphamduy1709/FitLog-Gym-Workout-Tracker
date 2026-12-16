package com.example.fitlog.ui.history.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.ui.history.SessionSummary
import com.example.fitlog.ui.history.formatKg
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Reusable card of one saved workout (Lesson 6). The whole card is one touch target
 * (well above 48dp) and TalkBack reads its texts as a single item.
 */
@Composable
fun SessionSummaryCard(
    summary: SessionSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {}
            .testTag(HistoryTestTags.sessionCard(summary.sessionId))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summary.dateText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SessionStat(icon = Icons.Filled.Timer, text = summary.durationText)
                SessionStat(icon = Icons.Filled.FitnessCenter, text = "${summary.exerciseCount} bài tập")
                SessionStat(icon = Icons.Filled.MonitorWeight, text = "${formatKg(summary.totalVolumeKg)} kg")
            }
        }
    }
}

@Composable
private fun SessionStat(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Decorative: the text next to it says what the number is.
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SessionSummaryCardPreview() {
    FitlogTheme {
        SessionSummaryCard(
            summary = SessionSummary(
                sessionId = 1L,
                title = "Push Day",
                dateText = "12/12/2026 18:30",
                durationText = "45 phút",
                exerciseCount = 3,
                totalVolumeKg = 2400.0
            ),
            onClick = {}
        )
    }
}
