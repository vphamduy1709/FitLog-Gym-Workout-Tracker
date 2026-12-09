package com.example.fitlog.data.model

data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: String,
    val imageUrl: String = "",
    val instructions: List<String> = emptyList()
)
