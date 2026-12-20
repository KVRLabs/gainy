package com.kvrae.gainy.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class RoutineExerciseWithExercise(
    @Embedded val routineExercise: RoutineExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
)

data class RoutineWithExercises(
    @Embedded val routine: RoutineEntity,
    @Relation(
        entity = RoutineExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "routineId",
    )
    val exercises: List<RoutineExerciseWithExercise>,
)

data class WorkoutExerciseWithDetails(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<WorkoutSetEntity>,
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workoutId",
    )
    val exercises: List<WorkoutExerciseWithDetails>,
)

/** One working set joined with its exercise, used to compute personal records. */
data class SetWithExercise(
    val exerciseId: String,
    val exerciseName: String,
    val weight: Double,
    val reps: Int,
    val completedAt: Long,
)

/** A completed set from a finished workout, with what progress statistics need. */
data class CompletedSetRow(
    val exerciseId: String,
    val exerciseName: String,
    val primaryMuscles: List<String>,
    val workoutId: String,
    val workoutStartedAt: Long,
    val weight: Double,
    val reps: Int,
    val type: String,
)
