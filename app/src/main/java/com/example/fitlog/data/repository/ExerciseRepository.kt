package com.example.fitlog.data.repository

import com.example.fitlog.data.model.Exercise
import com.example.fitlog.data.model.MuscleGroup

interface ExerciseRepository {
    suspend fun getExercises(): List<Exercise>
    suspend fun getExerciseById(id: String): Exercise?
}

/**
 * Fake repository used during parallel development (Sprint 1)
 * so ActiveWorkoutLogger (Dev B) does not have to wait for Retrofit API (Dev A).
 */
class FakeExerciseRepository : ExerciseRepository {
    private val sampleExercises = listOf(
        Exercise(
            id = "bench_press",
            name = "Barbell Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Barbell",
            instructions = listOf(
                "Nằm ngửa trên ghế phẳng, hai chân đặt vững trên sàn.",
                "Hạ thanh đòn có kiểm soát xuống giữa ngực rồi đẩy thẳng lên."
            )
        ),
        Exercise(
            id = "incline_dumbbell_press",
            name = "Incline Dumbbell Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = "Dumbbell",
            instructions = listOf(
                "Chỉnh ghế nghiêng 30 độ, cầm tạ đơn ngang vai.",
                "Đẩy tạ lên cao rồi hạ chậm về vị trí ban đầu."
            )
        ),
        Exercise(
            id = "barbell_row",
            name = "Bent-Over Barbell Row",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Barbell",
            instructions = listOf(
                "Gập hông giữ lưng thẳng, hai tay nắm thanh đòn rộng hơn vai.",
                "Kéo thanh đòn về phía bụng dưới, siết cơ lưng giữa."
            )
        ),
        Exercise(
            id = "lat_pulldown",
            name = "Lat Pulldown",
            muscleGroup = MuscleGroup.BACK,
            equipment = "Machine",
            instructions = listOf(
                "Ngồi cố định đùi, nắm thanh kéo rộng hơn vai.",
                "Kéo thanh xuống ngang ngực trên, giữ ngực mở."
            )
        ),
        Exercise(
            id = "barbell_squat",
            name = "Barbell Back Squat",
            muscleGroup = MuscleGroup.LEGS,
            equipment = "Barbell",
            instructions = listOf(
                "Đặt thanh đòn lên cầu vai, hai chân mở rộng bằng vai.",
                "Hạ hông xuống sâu có kiểm soát rồi đạp mạnh đứng lên."
            )
        ),
        Exercise(
            id = "overhead_press",
            name = "Overhead Press",
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = "Barbell",
            instructions = listOf(
                "Đứng thẳng, gồng core, cầm thanh đòn trước vai.",
                "Đẩy thẳng qua đầu rồi hạ chậm về ngang xương đòn."
            )
        ),
        Exercise(
            id = "dumbbell_curl",
            name = "Dumbbell Bicep Curl",
            muscleGroup = MuscleGroup.ARMS,
            equipment = "Dumbbell",
            instructions = listOf(
                "Đứng thẳng, khuỷu tay ép sát thân người.",
                "Cuộn tạ lên vai và hạ chậm có kiểm soát."
            )
        ),
        Exercise(
            id = "plank",
            name = "Forearm Plank",
            muscleGroup = MuscleGroup.CORE,
            equipment = "Bodyweight",
            instructions = listOf(
                "Chống khuỷu tay vuông góc dưới vai, giữ thân người thẳng.",
                "Siết chặt cơ bụng và hít thở đều."
            )
        )
    )

    override suspend fun getExercises(): List<Exercise> = sampleExercises

    override suspend fun getExerciseById(id: String): Exercise? =
        sampleExercises.firstOrNull { it.id == id }
}
