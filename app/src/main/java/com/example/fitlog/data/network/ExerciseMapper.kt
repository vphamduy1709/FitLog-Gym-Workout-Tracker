package com.example.fitlog.data.network

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup
import java.util.Locale

const val EXERCISE_IMAGE_BASE_URL =
    "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"

/**
 * Converts a raw [ExerciseDto] from `free-exercise-db` into the domain [Exercise] model.
 * Returns `null` if required identifiers (`id` or `name`) are missing or blank.
 */
fun ExerciseDto.toExercise(): Exercise? {
    val validId = id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val validName = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    return Exercise(
        id = validId,
        name = validName,
        muscleGroup = mapPrimaryMuscle(primaryMuscles),
        equipment = formatEquipment(equipment),
        imageUrl = buildImageUrl(images),
        instructions = instructions
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    )
}

internal fun mapPrimaryMuscle(muscles: List<String>?): MuscleGroup {
    val primary = muscles
        .orEmpty()
        .asSequence()
        .map { it.trim().lowercase(Locale.ROOT) }
        .firstOrNull { it.isNotEmpty() }
        ?: return MuscleGroup.OTHER

    return when (primary) {
        "chest" -> MuscleGroup.CHEST
        "lats", "middle back", "lower back", "traps", "trapezius" -> MuscleGroup.BACK
        "quadriceps", "hamstrings", "glutes", "calves", "abductors", "adductors" -> MuscleGroup.LEGS
        "shoulders", "neck" -> MuscleGroup.SHOULDERS
        "biceps", "triceps", "forearms" -> MuscleGroup.ARMS
        "abdominals" -> MuscleGroup.CORE
        else -> MuscleGroup.OTHER
    }
}

internal fun formatEquipment(rawEquipment: String?): String {
    val normalized = rawEquipment?.trim()?.lowercase(Locale.ROOT)
    if (normalized.isNullOrEmpty() || normalized == "body only" || normalized == "bodyweight") {
        return "Bodyweight"
    }

    return normalized
        .split(Regex("\\s+"))
        .joinToString(" ") { word ->
            word.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        }
}

internal fun buildImageUrl(images: List<String>?): String {
    val firstImage = images
        .orEmpty()
        .firstOrNull { it.isNotBlank() }
        ?.trim()
        ?: return ""

    return if (firstImage.startsWith("http://") || firstImage.startsWith("https://")) {
        firstImage
    } else {
        EXERCISE_IMAGE_BASE_URL + firstImage.trimStart('/')
    }
}
