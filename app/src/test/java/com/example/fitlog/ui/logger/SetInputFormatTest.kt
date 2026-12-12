package com.example.fitlog.ui.logger

import org.junit.Assert.assertEquals
import org.junit.Test

class SetInputFormatTest {

    @Test
    fun sanitizeWeightInput_commaAndLetters_returnsDotDecimal() {
        // Arrange
        val raw = "62,5kg"

        // Act
        val result = sanitizeWeightInput(raw)

        // Assert
        assertEquals("62.5", result)
    }

    @Test
    fun sanitizeWeightInput_multipleSeparators_keepsOnlyFirst() {
        // Arrange
        val raw = "1.2.5"

        // Act
        val result = sanitizeWeightInput(raw)

        // Assert
        assertEquals("1.25", result)
    }

    @Test
    fun sanitizeWeightInput_trailingSeparator_isKeptWhileTyping() {
        // Arrange
        val raw = "62."

        // Act
        val result = sanitizeWeightInput(raw)

        // Assert
        assertEquals("62.", result)
    }

    @Test
    fun sanitizeRepsInput_nonDigitsAndTooLong_keepsAtMostThreeDigits() {
        // Arrange
        val raw = "1a2-34"

        // Act
        val result = sanitizeRepsInput(raw)

        // Assert
        assertEquals("123", result)
    }

    @Test
    fun formatElapsed_underOneHour_returnsMinutesAndSeconds() {
        // Arrange
        val seconds = 754L

        // Act
        val result = formatElapsed(seconds)

        // Assert
        assertEquals("12:34", result)
    }

    @Test
    fun formatElapsed_overOneHour_includesHours() {
        // Arrange
        val seconds = 3_725L

        // Act
        val result = formatElapsed(seconds)

        // Assert
        assertEquals("1:02:05", result)
    }
}
