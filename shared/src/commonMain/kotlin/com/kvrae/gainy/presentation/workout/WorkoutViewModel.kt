package com.kvrae.gainy.presentation.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.kvrae.gainy.domain.model.*
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.core.randomId

class WorkoutViewModel(private val repository: WorkoutRepository) : ViewModel() {
    var uiState by mutableStateOf(WorkoutUiState())
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = WorkoutUiState(
            routines = repository.getTemplates(),
            history = repository.getHistory(),
            personalRecords = repository.getPersonalRecords(),
            activeWorkout = uiState.activeWorkout
        )
    }

    fun createTemplate(name: String, description: String, exerciseNames: List<String>) {
        if (name.isBlank()) return
        val exercises = exerciseNames.filter { it.isNotBlank() }.map { rawName ->
            ExerciseTemplate(name = rawName.trim())
        }
        val template = WorkoutTemplate(name = name.trim(), description = description.trim(), exercises = exercises)
        repository.createTemplate(template)
        refresh()
    }

    fun deleteTemplate(templateId: String) {
        repository.deleteTemplate(templateId)
        refresh()
    }

    fun startWorkout(template: WorkoutTemplate) {
        val sessionExercises = template.exercises.map { exercise ->
            WorkoutExerciseEntry(name = exercise.name, notes = exercise.notes)
        }
        val session = WorkoutSession(
            title = template.name,
            exercises = sessionExercises
        )
        uiState = uiState.copy(activeWorkout = session)
    }

    fun updateWorkoutNotes(notes: String) {
        val current = uiState.activeWorkout ?: return
        uiState = uiState.copy(activeWorkout = current.copy(notes = notes))
    }

    fun updateExerciseNotes(exerciseId: String, notes: String) {
        val current = uiState.activeWorkout ?: return
        val updatedExercises = current.exercises.map { exercise ->
            if (exercise.id == exerciseId) exercise.copy(notes = notes) else exercise
        }
        uiState = uiState.copy(activeWorkout = current.copy(exercises = updatedExercises))
    }

    fun logSet(exerciseId: String, reps: Int, weight: Double, isWarmup: Boolean) {
        val current = uiState.activeWorkout ?: return
        val updatedExercises = current.exercises.map { exercise ->
            if (exercise.id == exerciseId) {
                val updatedSets = exercise.sets + WorkoutSetEntry(
                    id = randomId(),
                    reps = reps,
                    weight = weight,
                    isWarmup = isWarmup
                )
                exercise.copy(sets = updatedSets)
            } else {
                exercise
            }
        }
        val updatedWorkout = current.copy(exercises = updatedExercises)
        uiState = uiState.copy(activeWorkout = updatedWorkout)
        repository.trackSet(updatedWorkout.exercises.firstOrNull { it.id == exerciseId }?.name.orEmpty(), weight, reps)
        refresh()
    }

    fun finishWorkout(durationSeconds: Long) {
        val current = uiState.activeWorkout ?: return
        val completed = current.copy(endedAt = currentTimeMillis(), durationSeconds = durationSeconds)
        repository.saveWorkout(completed)
        uiState = uiState.copy(activeWorkout = null)
        refresh()
    }

    fun clearActiveWorkout() {
        uiState = uiState.copy(activeWorkout = null)
    }
}
