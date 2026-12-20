package com.kvrae.gainy.presentation.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ExercisesUiState(
    val query: String = "",
    val muscle: String? = null,
    val muscles: List<String> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val isLoading: Boolean = true,
)

class ExercisesViewModel(repository: ExerciseRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val muscle = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExercisesUiState> = combine(
        repository.observeExercises(),
        query,
        muscle,
    ) { all, currentQuery, currentMuscle ->
        ExercisesUiState(
            query = currentQuery,
            muscle = currentMuscle,
            muscles = all.flatMap { it.primaryMuscles }.distinct().sorted(),
            exercises = filterExercises(all, currentQuery, currentMuscle),
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onMuscleSelected(value: String?) {
        muscle.value = value
    }
}

/** Matches every word of [query] against the name, in any order (e.g. "press bench"). */
fun filterExercises(exercises: List<Exercise>, query: String, muscle: String?): List<Exercise> {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return exercises.filter { exercise ->
        val name = exercise.name.lowercase()
        (muscle == null || muscle in exercise.primaryMuscles) && tokens.all { it in name }
    }
}
