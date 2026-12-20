package com.kvrae.gainy.presentation.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.repository.ExerciseRepository
import com.kvrae.gainy.domain.repository.RoutineRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutUiState(
    val routines: List<Routine> = emptyList(),
    val history: List<Workout> = emptyList(),
    val personalRecords: List<PersonalRecord> = emptyList(),
    val activeWorkout: Workout? = null,
)

class WorkoutViewModel(
    private val workouts: WorkoutRepository,
    private val routines: RoutineRepository,
    private val exercises: ExerciseRepository,
) : ViewModel() {

    val uiState: StateFlow<WorkoutUiState> = combine(
        routines.observeRoutines(),
        workouts.observeHistory(),
        workouts.observePersonalRecords(),
        workouts.observeActiveWorkout(),
    ) { routineList, history, records, active ->
        WorkoutUiState(routineList, history, records, active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

    fun createRoutine(name: String, description: String, exerciseNames: List<String>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val ids = exerciseNames.filter { it.isNotBlank() }.map { exercises.findOrCreate(it).id }
            routines.saveRoutine(id = null, name = name, description = description, exerciseIds = ids)
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch { routines.deleteRoutine(routineId) }
    }

    fun startWorkout(routineId: String?) {
        viewModelScope.launch { workouts.startWorkout(routineId) }
    }

    fun updateWorkoutNotes(notes: String) {
        viewModelScope.launch { workouts.updateNotes(notes) }
    }

    fun updateExerciseNotes(workoutExerciseId: String, notes: String) {
        viewModelScope.launch { workouts.updateExerciseNotes(workoutExerciseId, notes) }
    }

    fun logSet(workoutExerciseId: String, reps: Int, weight: Double, isWarmup: Boolean) {
        viewModelScope.launch {
            workouts.logSet(workoutExerciseId, reps, weight, if (isWarmup) SetType.WARMUP else SetType.NORMAL)
        }
    }

    fun finishWorkout() {
        viewModelScope.launch { workouts.finishWorkout() }
    }

    fun discardWorkout() {
        viewModelScope.launch { workouts.discardWorkout() }
    }
}
