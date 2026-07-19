package com.kvrae.gainy.domain.model

import java.util.UUID

data class WorkoutTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val exercises: List<ExerciseTemplate>,
    val createdAt: Long = System.currentTimeMillis()
)

data class ExerciseTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val muscleGroup: String = "General",
    val notes: String = ""
)

data class WorkoutSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val durationSeconds: Long = 0,
    val notes: String = "",
    val exercises: List<WorkoutExerciseEntry>
)

data class WorkoutExerciseEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val notes: String = "",
    val sets: List<WorkoutSetEntry> = emptyList()
)

data class WorkoutSetEntry(
    val id: String = UUID.randomUUID().toString(),
    val reps: Int,
    val weight: Double,
    val isWarmup: Boolean = false,
    val rir: Int = 0
)

data class PersonalRecord(
    val id: String = UUID.randomUUID().toString(),
    val exerciseName: String,
    val weight: Double,
    val reps: Int,
    val estimated1RM: Double,
    val date: Long = System.currentTimeMillis()
)

data class WorkoutUiState(
    val routines: List<WorkoutTemplate> = emptyList(),
    val history: List<WorkoutSession> = emptyList(),
    val personalRecords: List<PersonalRecord> = emptyList(),
    val activeWorkout: WorkoutSession? = null
)
