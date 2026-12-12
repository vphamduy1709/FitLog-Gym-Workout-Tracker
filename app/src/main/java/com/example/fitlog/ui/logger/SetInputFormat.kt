package com.example.fitlog.ui.logger

import java.util.Locale

private const val MAX_WEIGHT_LENGTH = 6
private const val MAX_REPS_DIGITS = 3

/**
 * Keeps only ASCII digits and a single decimal separator.
 * A comma (used by Vietnamese/European keyboards) is converted to a dot.
 * Example: "62,5kg" -> "62.5".
 */
fun sanitizeWeightInput(raw: String): String {
    val result = StringBuilder()
    var hasDecimalPoint = false
    for (char in raw.replace(',', '.')) {
        when {
            char in '0'..'9' -> result.append(char)
            char == '.' && !hasDecimalPoint -> {
                hasDecimalPoint = true
                result.append(char)
            }
        }
    }
    return result.toString().take(MAX_WEIGHT_LENGTH)
}

/**
 * Keeps only ASCII digits, at most [MAX_REPS_DIGITS] of them. Example: "1a2" -> "12".
 */
fun sanitizeRepsInput(raw: String): String =
    raw.filter { it in '0'..'9' }.take(MAX_REPS_DIGITS)

/**
 * Formats elapsed workout time as `mm:ss`, or `h:mm:ss` once it reaches one hour.
 */
fun formatElapsed(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, secs)
    }
}
