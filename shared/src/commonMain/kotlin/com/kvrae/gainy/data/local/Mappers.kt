package com.kvrae.gainy.data.local

import com.kvrae.gainy.data.local.entity.ExerciseEntity
import com.kvrae.gainy.data.local.entity.RoutineWithExercises
import com.kvrae.gainy.data.local.entity.WorkoutSetEntity
import com.kvrae.gainy.data.local.entity.WorkoutWithExercises
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.domain.model.RoutineExercise
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.model.WorkoutExercise
import com.kvrae.gainy.domain.model.WorkoutSet

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    category = category,
    equipment = equipment,
    level = level,
    mechanic = mechanic,
    force = force,
    primaryMuscles = primaryMuscles,
    secondaryMuscles = secondaryMuscles,
    instructions = instructions,
    isCustom = isCustom,
)

fun RoutineWithExercises.toDomain() = Routine(
    id = routine.id,
    name = routine.name,
    description = routine.description,
    createdAt = routine.createdAt,
    exercises = exercises
        .sortedBy { it.routineExercise.position }
        .map {
            val entry = it.routineExercise
            RoutineExercise(
                id = entry.id,
                exercise = it.exercise.toDomain(),
                notes = entry.notes,
                targetSets = entry.targetSets,
                targetReps = entry.targetReps,
                targetWeight = entry.targetWeight,
                restSeconds = entry.restSeconds,
                supersetGroup = entry.supersetGroup,
            )
        },
)

fun WorkoutWithExercises.toDomain() = Workout(
    id = workout.id,
    title = workout.title,
    routineId = workout.routineId,
    startedAt = workout.startedAt,
    endedAt = workout.endedAt,
    durationSeconds = workout.durationSeconds,
    notes = workout.notes,
    exercises = exercises
        .sortedBy { it.workoutExercise.position }
        .map { details ->
            WorkoutExercise(
                id = details.workoutExercise.id,
                exercise = details.exercise.toDomain(),
                notes = details.workoutExercise.notes,
                sets = details.sets.sortedBy { it.position }.map { it.toDomain() },
                restSeconds = details.workoutExercise.restSeconds,
                supersetGroup = details.workoutExercise.supersetGroup,
            )
        },
)

fun WorkoutSetEntity.toDomain() = WorkoutSet(
    id = id,
    reps = reps,
    weight = weight,
    type = SetType.entries.firstOrNull { it.name == type } ?: SetType.NORMAL,
    rir = rir,
    completedAt = completedAt,
    isCompleted = isCompleted,
    rpe = rpe,
)
