package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.ui.logger.RestTimerState
import com.example.fitlog.ui.logger.formatElapsed
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Stateless rest countdown bar (Lesson 5 - State Hoisting). TextButtons keep the 48dp minimum
 * touch target (Lesson 4).
 */
@Composable
fun RestTimerBar(
    restTimer: RestTimerState,
    onAddTime: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val remainingText = formatElapsed(restTimer.remainingSeconds.toLong())
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.testTag(LoggerTestTags.REST_TIMER_BAR)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Filled.Timer, contentDescription = null)
                Text(text = "Nghỉ", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(LoggerTestTags.REST_TIMER_REMAINING)
                        .clearAndSetSemantics { contentDescription = "Còn nghỉ $remainingText" }
                )
                TextButton(
                    onClick = onAddTime,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(LoggerTestTags.REST_ADD_TIME_BUTTON)
                        .semantics { contentDescription = "Thêm 15 giây nghỉ" }
                ) {
                    Text("+15s")
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(LoggerTestTags.REST_SKIP_BUTTON)
                ) {
                    Text("Bỏ qua")
                }
            }
            LinearProgressIndicator(
                progress = { restTimer.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RestTimerBarPreview() {
    FitlogTheme {
        RestTimerBar(
            restTimer = RestTimerState(remainingSeconds = 75, totalSeconds = 90),
            onAddTime = {},
            onSkip = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
