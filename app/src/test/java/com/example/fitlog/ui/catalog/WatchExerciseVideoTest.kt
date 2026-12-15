package com.example.fitlog.ui.catalog

import com.example.fitlog.ui.navigation.FitLogRoutes
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchExerciseVideoTest {

    @Test
    fun buildYouTubeSearchUrl_encodesExerciseNameAndTutorialQuery() {
        // Arrange & Act
        val url = buildYouTubeSearchUrl("Barbell Bench Press")

        // Assert
        assertEquals(
            "https://www.youtube.com/results?search_query=Barbell+Bench+Press+exercise+tutorial",
            url
        )
    }

    @Test
    fun buildYouTubeSearchUrl_normalizesWhitespaceAndEncodesSpecialChars() {
        // Arrange & Act
        val url = buildYouTubeSearchUrl("  90/90   Hip & Hamstring  ")

        // Assert
        assertEquals(
            "https://www.youtube.com/results?search_query=90%2F90+Hip+%26+Hamstring+exercise+tutorial",
            url
        )
    }

    @Test
    fun buildYouTubeSearchUrl_blankName_fallsBackToGenericQuery() {
        // Arrange & Act
        val url = buildYouTubeSearchUrl("   ")

        // Assert
        assertEquals(
            "https://www.youtube.com/results?search_query=exercise+tutorial",
            url
        )
    }

    @Test
    fun exerciseDetailRoute_encodesSlashesAndSpacesSafely() {
        // Arrange & Act & Assert
        assertEquals("exercise_detail/bench_press", FitLogRoutes.exerciseDetail("bench_press"))
        assertEquals(
            "exercise_detail/90%2F90_Hamstring",
            FitLogRoutes.exerciseDetail("90/90_Hamstring")
        )
        assertEquals(
            "exercise_detail/3%2F4%20Sit-Up",
            FitLogRoutes.exerciseDetail("3/4 Sit-Up")
        )
    }
}
