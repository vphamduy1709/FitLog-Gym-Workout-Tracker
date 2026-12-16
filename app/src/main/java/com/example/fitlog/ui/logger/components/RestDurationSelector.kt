package com.example.fitlog.ui.logger.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.fitlog.ui.logger.REST_DURATION_OPTIONS
import com.example.fitlog.ui.theme.FitlogTheme

/**
 * Lets the user pick the default rest length (stored in Preferences DataStore, Lesson 9).
 * FilterChip reserves a 48dp touch target even though it draws 32dp high (Lesson 4).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestDurationSelector(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Nghỉ mặc định:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        REST_DURATION_OPTIONS.forEach { seconds ->
            FilterChip(
                selected = seconds == selectedSeconds,
                onClick = { onSelect(seconds) },
                label = { Text("${seconds}s") },
                modifier = Modifier
                    .testTag(LoggerTestTags.restDurationChip(seconds))
                    .semantics { contentDescription = "Nghỉ mặc định $seconds giây" }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RestDurationSelectorPreview() {
    FitlogTheme {
        RestDurationSelector(
            selectedSeconds = 90,
            onSelect = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
