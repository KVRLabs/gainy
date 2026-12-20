package com.kvrae.gainy.domain.model

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId
import kotlinx.serialization.Serializable

@Serializable
data class WorkoutTemplate(
    val id: String = randomId(),
    val name: String,
    val description: String = "",
    val exercises: List<ExerciseTemplate> = emptyList(),
    val createdAt: Long = currentTimeMillis()
)

@Serializable
data class ExerciseTemplate(
    val id: String = randomId(),
    val name: String,
    val muscleGroup: String = "General",
    val notes: String = ""
)

@Serializable
data class WorkoutSession(
    val id: String = randomId(),
    val title: String,
    val startedAt: Long = currentTimeMillis(),
    val endedAt: Long? = null,
    val durationSeconds: Long = 0,
    val notes: String = "",
    val exercises: List<WorkoutExerciseEntry> = emptyList()
)

@Serializable
data class WorkoutExerciseEntry(
    val id: String = randomId(),
    val name: String,
    val notes: String = "",
    val sets: List<WorkoutSetEntry> = emptyList()
)

@Serializable
data class WorkoutSetEntry(
    val id: String = randomId(),
    val reps: Int,
    val weight: Double,
    val isWarmup: Boolean = false,
    val rir: Int = 0
)

@Serializable
data class PersonalRecord(
    val id: String = randomId(),
    val exerciseName: String,
    val weight: Double,
    val reps: Int,
    val estimated1RM: Double,
    val date: Long = currentTimeMillis()
)

data class WorkoutUiState(
    val routines: List<WorkoutTemplate> = emptyList(),
    val history: List<WorkoutSession> = emptyList(),
    val personalRecords: List<PersonalRecord> = emptyList(),
    val activeWorkout: WorkoutSession? = null
)
