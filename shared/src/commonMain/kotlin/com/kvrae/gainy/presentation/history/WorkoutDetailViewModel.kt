package com.kvrae.gainy.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface WorkoutDetailUiState {
    data object Loading : WorkoutDetailUiState
    data object Deleted : WorkoutDetailUiState
    data class Loaded(val workout: Workout) : WorkoutDetailUiState
}

class WorkoutDetailViewModel(
    private val workoutId: String,
    private val workouts: WorkoutRepository,
) : ViewModel() {

    val uiState: StateFlow<WorkoutDetailUiState> = workouts.observeWorkout(workoutId)
        .map { it?.let(WorkoutDetailUiState::Loaded) ?: WorkoutDetailUiState.Deleted }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutDetailUiState.Loading)

    fun updateDetails(title: String, notes: String) = launch { workouts.updateWorkoutDetails(workoutId, title, notes) }
    fun updateSet(setId: String, reps: Int, weightKg: Double) = launch { workouts.updateSet(setId, reps, weightKg) }
    fun setSetType(setId: String, type: SetType) = launch { workouts.setSetType(setId, type) }
    fun setSetRpe(setId: String, rpe: Double?) = launch { workouts.setSetRpe(setId, rpe) }
    fun deleteSet(setId: String) = launch { workouts.deleteSet(setId) }
    fun addSet(workoutExerciseId: String) = launch { workouts.addSet(workoutExerciseId, completed = true) }
    fun removeExercise(workoutExerciseId: String) = launch { workouts.removeExercise(workoutExerciseId) }
    fun deleteWorkout() = launch { workouts.deleteWorkout(workoutId) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
