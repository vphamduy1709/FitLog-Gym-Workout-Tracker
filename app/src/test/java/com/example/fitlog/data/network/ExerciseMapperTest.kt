package com.example.fitlog.data.network

import com.example.fitlog.data.model.MuscleGroup
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseMapperTest {

    @Test
    fun toExercise_validDto_mapsAllFieldsCorrectly() {
        // Arrange
        val dto = ExerciseDto(
            id = "Alternate_Incline_Dumbbell_Curl",
            name = "Alternate Incline Dumbbell Curl",
            equipment = "dumbbell",
            primaryMuscles = listOf("biceps"),
            secondaryMuscles = listOf("forearms"),
            instructions = listOf("  Sit down on an incline bench.  ", ""),
            images = listOf(
                "Alternate_Incline_Dumbbell_Curl/0.jpg",
                "Alternate_Incline_Dumbbell_Curl/1.jpg"
            )
        )

        // Act
        val exercise = dto.toExercise()

        // Assert
        assertNotNull(exercise)
        exercise!!
        assertEquals("Alternate_Incline_Dumbbell_Curl", exercise.id)
        assertEquals("Alternate Incline Dumbbell Curl", exercise.name)
        assertEquals(MuscleGroup.ARMS, exercise.muscleGroup)
        assertEquals("Dumbbell", exercise.equipment)
        assertEquals(
            "${EXERCISE_IMAGE_BASE_URL}Alternate_Incline_Dumbbell_Curl/0.jpg",
            exercise.imageUrl
        )
        assertEquals(listOf("Sit down on an incline bench."), exercise.instructions)
    }

    @Test
    fun mapPrimaryMuscle_allKnownFreeExerciseDbValues_mapToExpectedMuscleGroups() {
        // Arrange
        val expectedMappings = mapOf(
            "chest" to MuscleGroup.CHEST,
            "lats" to MuscleGroup.BACK,
            "middle back" to MuscleGroup.BACK,
            "lower back" to MuscleGroup.BACK,
            "traps" to MuscleGroup.BACK,
            "trapezius" to MuscleGroup.BACK,
            "quadriceps" to MuscleGroup.LEGS,
            "hamstrings" to MuscleGroup.LEGS,
            "glutes" to MuscleGroup.LEGS,
            "calves" to MuscleGroup.LEGS,
            "abductors" to MuscleGroup.LEGS,
            "adductors" to MuscleGroup.LEGS,
            "shoulders" to MuscleGroup.SHOULDERS,
            "neck" to MuscleGroup.SHOULDERS,
            "biceps" to MuscleGroup.ARMS,
            "triceps" to MuscleGroup.ARMS,
            "forearms" to MuscleGroup.ARMS,
            "abdominals" to MuscleGroup.CORE,
            "unknown_muscle" to MuscleGroup.OTHER
        )

        // Act & Assert
        expectedMappings.forEach { (rawMuscle, expectedGroup) ->
            assertEquals(
                "Failed for muscle '$rawMuscle'",
                expectedGroup,
                mapPrimaryMuscle(listOf(rawMuscle))
            )
        }
        assertEquals(MuscleGroup.OTHER, mapPrimaryMuscle(null))
        assertEquals(MuscleGroup.OTHER, mapPrimaryMuscle(emptyList()))
    }

    @Test
    fun toExercise_missingOptionalFields_usesSafeDefaults() {
        // Arrange
        val dto = ExerciseDto(
            id = "Push_Up",
            name = "Push Up",
            equipment = "body only",
            primaryMuscles = null,
            instructions = null,
            images = emptyList()
        )

        // Act
        val exercise = dto.toExercise()

        // Assert
        assertNotNull(exercise)
        exercise!!
        assertEquals(MuscleGroup.OTHER, exercise.muscleGroup)
        assertEquals("Bodyweight", exercise.equipment)
        assertEquals("", exercise.imageUrl)
        assertEquals(emptyList<String>(), exercise.instructions)
    }

    @Test
    fun toExercise_nullEquipment_defaultsToBodyweight() {
        // Arrange
        val dto = ExerciseDto(id = "Plank", name = "Plank", equipment = null)

        // Act
        val exercise = dto.toExercise()

        // Assert
        assertEquals("Bodyweight", exercise?.equipment)
    }

    @Test
    fun toExercise_missingIdOrName_returnsNull() {
        assertNull(ExerciseDto(id = null, name = "Bench Press").toExercise())
        assertNull(ExerciseDto(id = "   ", name = "Bench Press").toExercise())
        assertNull(ExerciseDto(id = "bench", name = null).toExercise())
        assertNull(ExerciseDto(id = "bench", name = " ").toExercise())
    }

    @Test
    fun buildImageUrl_absoluteUrl_isNotDoublePrefixed() {
        val fullUrl = "https://example.com/images/squat.jpg"
        assertEquals(fullUrl, buildImageUrl(listOf(fullUrl)))
    }

    @Test
    fun moshiAdapter_parsesFreeExerciseDbJsonArray_correctly() {
        // Arrange
        val sampleJson = """
            [
              {
                "id": "Barbell_Bench_Press_-_Medium_Grip",
                "name": "Barbell Bench Press - Medium Grip",
                "force": "push",
                "level": "beginner",
                "mechanic": "compound",
                "equipment": "barbell",
                "primaryMuscles": ["chest"],
                "secondaryMuscles": ["shoulders", "triceps"],
                "instructions": [
                  "Lie back on a flat bench.",
                  "Lower the bar to your mid chest."
                ],
                "category": "strength",
                "images": ["Barbell_Bench_Press_-_Medium_Grip/0.jpg"]
              }
            ]
        """.trimIndent()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val listType = Types.newParameterizedType(List::class.java, ExerciseDto::class.java)
        val adapter = moshi.adapter<List<ExerciseDto>>(listType)

        // Act
        val parsed = adapter.fromJson(sampleJson)
        val exercises = parsed.orEmpty().mapNotNull { it.toExercise() }

        // Assert
        assertEquals(1, exercises.size)
        val bench = exercises.first()
        assertEquals("Barbell_Bench_Press_-_Medium_Grip", bench.id)
        assertEquals("Barbell Bench Press - Medium Grip", bench.name)
        assertEquals(MuscleGroup.CHEST, bench.muscleGroup)
        assertEquals("Barbell", bench.equipment)
        assertEquals(
            "${EXERCISE_IMAGE_BASE_URL}Barbell_Bench_Press_-_Medium_Grip/0.jpg",
            bench.imageUrl
        )
        assertEquals(2, bench.instructions.size)
    }
}
