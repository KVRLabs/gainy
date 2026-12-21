package com.kvrae.gainy.presentation.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.data.timer.RestTimer
import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.model.WorkoutSet
import com.kvrae.gainy.domain.repository.RoutineRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.domain.usecase.isLastInSuperset
import com.kvrae.gainy.domain.usecase.recordsByWorkout
import kotlinx.coroutines.flow.map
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
    /** workoutId -> exerciseId -> records set in that workout. */
    val prsByWorkout: Map<String, Map<String, Set<RecordType>>> = emptyMap(),
)

class WorkoutViewModel(
    private val workouts: WorkoutRepository,
    private val routines: RoutineRepository,
    private val restTimer: RestTimer,
) : ViewModel() {

    val uiState: StateFlow<WorkoutUiState> = combine(
        routines.observeRoutines(),
        workouts.observeHistory(),
        workouts.observePersonalRecords(),
        workouts.observeActiveWorkout(),
        workouts.observeLoggedSets().map { recordsByWorkout(it) },
    ) { routineList, history, records, active, prs ->
        WorkoutUiState(routineList, history, records, active, prs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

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

    fun updateSet(setId: String, reps: Int, weightKg: Double) {
        viewModelScope.launch { workouts.updateSet(setId, reps, weightKg) }
    }

    fun setSetType(setId: String, type: SetType) {
        viewModelScope.launch { workouts.setSetType(setId, type) }
    }

    fun setSetRpe(setId: String, rpe: Double?) {
        viewModelScope.launch { workouts.setSetRpe(setId, rpe) }
    }

    fun toggleSetCompleted(set: WorkoutSet) {
        val completing = !set.isCompleted
        viewModelScope.launch { workouts.setSetCompleted(set.id, completing) }
        if (completing) startRestAfter(set)
    }

    /** Starts the rest timer after a completed set, except mid-superset (go straight to the next exercise). */
    private fun startRestAfter(set: WorkoutSet) {
        val exercises = uiState.value.activeWorkout?.exercises ?: return
        val index = exercises.indexOfFirst { entry -> entry.sets.any { it.id == set.id } }
        if (index < 0) return
        if (!isLastInSuperset(exercises.map { it.supersetGroup }, index)) return
        val entry = exercises[index]
        restTimer.start(entry.restSeconds, entry.exercise.name)
    }

    fun addSet(workoutExerciseId: String) {
        viewModelScope.launch { workouts.addSet(workoutExerciseId) }
    }

    fun setRestSeconds(workoutExerciseId: String, seconds: Int) {
        viewModelScope.launch { workouts.setRestSeconds(workoutExerciseId, seconds) }
    }

    fun supersetWithNext(workoutExerciseId: String) {
        viewModelScope.launch { workouts.supersetWithNext(workoutExerciseId) }
    }

    fun removeFromSuperset(workoutExerciseId: String) {
        viewModelScope.launch { workouts.removeFromSuperset(workoutExerciseId) }
    }

    fun deleteSet(setId: String) {
        viewModelScope.launch { workouts.deleteSet(setId) }
    }

    fun addExercise(exerciseId: String) {
        viewModelScope.launch { workouts.addExercise(exerciseId) }
    }

    fun removeExercise(workoutExerciseId: String) {
        viewModelScope.launch { workouts.removeExercise(workoutExerciseId) }
    }

    fun finishWorkout() {
        restTimer.dismiss()
        viewModelScope.launch { workouts.finishWorkout() }
    }

    fun discardWorkout() {
        restTimer.dismiss()
        viewModelScope.launch { workouts.discardWorkout() }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch { workouts.deleteWorkout(workoutId) }
    }
}
