package com.kvrae.gainy.domain.model

data class Exercise(
    val id: String,
    val name: String,
    val category: String,
    val equipment: String?,
    val level: String?,
    val mechanic: String?,
    val force: String?,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val instructions: List<String>,
    val isCustom: Boolean,
)

data class Routine(
    val id: String,
    val name: String,
    val description: String,
    val exercises: List<RoutineExercise>,
    val createdAt: Long,
)

data class RoutineExercise(
    val id: String,
    val exercise: Exercise,
    val notes: String,
    val targetSets: Int = 3,
    val targetReps: Int? = null,
    /** Kilograms. */
    val targetWeight: Double? = null,
    val restSeconds: Int = 90,
    val supersetGroup: Int? = null,
)

data class Workout(
    val id: String,
    val title: String,
    val routineId: String?,
    val startedAt: Long,
    /** `null` while the workout is in progress. */
    val endedAt: Long?,
    val durationSeconds: Long,
    val notes: String,
    val exercises: List<WorkoutExercise>,
) {
    val isActive: Boolean get() = endedAt == null
}

data class WorkoutExercise(
    val id: String,
    val exercise: Exercise,
    val notes: String,
    val sets: List<WorkoutSet>,
    val restSeconds: Int = 90,
    val supersetGroup: Int? = null,
    /** Completed sets from the last finished workout with this exercise (active workout only). */
    val previousSets: List<WorkoutSet> = emptyList(),
)

data class WorkoutSet(
    val id: String,
    val reps: Int,
    /** Kilograms. */
    val weight: Double,
    val type: SetType,
    val rir: Int?,
    val completedAt: Long,
    val isCompleted: Boolean = true,
    val rpe: Double? = null,
)

enum class SetType { WARMUP, NORMAL, DROP, FAILURE }

data class PersonalRecord(
    val exerciseId: String,
    val exerciseName: String,
    val weight: Double,
    val reps: Int,
    val estimated1RM: Double,
    val date: Long,
)
