package com.kvrae.gainy.presentation.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.core.randomId
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.RoutineExercise
import com.kvrae.gainy.domain.repository.RoutineRepository
import com.kvrae.gainy.domain.repository.SettingsRepository
import com.kvrae.gainy.domain.usecase.linkWithNext
import com.kvrae.gainy.domain.usecase.unlink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoutineEditorUiState(
    val isNew: Boolean = true,
    val isLoading: Boolean = false,
    val name: String = "",
    val description: String = "",
    val exercises: List<RoutineExercise> = emptyList(),
    val showNameError: Boolean = false,
    val isSaved: Boolean = false,
)

class RoutineEditorViewModel(
    private val routineId: String?,
    private val routines: RoutineRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutineEditorUiState(isNew = routineId == null, isLoading = routineId != null))
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        if (routineId != null) {
            viewModelScope.launch {
                val routine = routines.getRoutine(routineId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        name = routine?.name.orEmpty(),
                        description = routine?.description.orEmpty(),
                        exercises = routine?.exercises.orEmpty(),
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, showNameError = false) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }

    /** Adds the exercise, or removes it if it is already in the routine. */
    fun toggleExercise(exercise: Exercise) = _uiState.update { state ->
        val exists = state.exercises.any { it.exercise.id == exercise.id }
        val updated = if (exists) {
            state.exercises.filterNot { it.exercise.id == exercise.id }
        } else {
            state.exercises + RoutineExercise(
                id = randomId(),
                exercise = exercise,
                notes = "",
                restSeconds = settings.settings.value.defaultRestSeconds,
            )
        }
        state.copy(exercises = updated)
    }

    /** Updates one exercise's targets (sets, reps, weight in kg, rest). */
    fun updateExercise(index: Int, transform: (RoutineExercise) -> RoutineExercise) = _uiState.update { state ->
        state.copy(exercises = state.exercises.mapIndexed { i, entry -> if (i == index) transform(entry) else entry })
    }

    fun removeAt(index: Int) = _uiState.update { state ->
        val groups = unlink(state.exercises.map { it.supersetGroup }, index)
        state.copy(
            exercises = state.exercises
                .mapIndexed { i, e -> e.copy(supersetGroup = groups[i]) }
                .filterIndexed { i, _ -> i != index }
        )
    }

    fun move(from: Int, to: Int) = _uiState.update { state ->
        if (to !in state.exercises.indices) return@update state
        val list = state.exercises.toMutableList()
        list.add(to, list.removeAt(from))
        state.copy(exercises = list)
    }

    fun supersetWithNext(index: Int) = regroup { linkWithNext(it, index) }

    fun removeFromSuperset(index: Int) = regroup { unlink(it, index) }

    private fun regroup(change: (List<Int?>) -> List<Int?>) = _uiState.update { state ->
        val groups = change(state.exercises.map { it.supersetGroup })
        state.copy(exercises = state.exercises.mapIndexed { i, e -> e.copy(supersetGroup = groups[i]) })
    }

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.update { it.copy(showNameError = true) }
            return
        }
        viewModelScope.launch {
            routines.saveRoutine(
                id = routineId,
                name = state.name,
                description = state.description,
                exercises = state.exercises,
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
