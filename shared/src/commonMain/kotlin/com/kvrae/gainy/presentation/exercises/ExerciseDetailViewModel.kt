package com.kvrae.gainy.presentation.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.ExerciseRecords
import com.kvrae.gainy.domain.model.ExerciseSessionPoint
import com.kvrae.gainy.domain.repository.ExerciseRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.domain.usecase.exerciseHistory
import com.kvrae.gainy.domain.usecase.exerciseRecords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

enum class ProgressMetric(val label: String) {
    ONE_REP_MAX("Est. 1RM"),
    TOP_WEIGHT("Heaviest"),
    VOLUME("Volume"),
}

enum class TimeRange(val label: String, val days: Int?) {
    THREE_MONTHS("3M", 90),
    YEAR("1Y", 365),
    ALL("All", null),
}

data class ExerciseDetailUiState(
    val exercise: Exercise? = null,
    val records: ExerciseRecords? = null,
    val history: List<ExerciseSessionPoint> = emptyList(),
    val metric: ProgressMetric = ProgressMetric.ONE_REP_MAX,
    val range: TimeRange = TimeRange.YEAR,
)

class ExerciseDetailViewModel(
    exerciseId: String,
    exercises: ExerciseRepository,
    workouts: WorkoutRepository,
) : ViewModel() {
    private val metric = MutableStateFlow(ProgressMetric.ONE_REP_MAX)
    private val range = MutableStateFlow(TimeRange.YEAR)

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        flow { emit(exercises.getExercise(exerciseId)) },
        workouts.observeLoggedSets(),
        metric,
        range,
    ) { exercise, sets, currentMetric, currentRange ->
        val mine = sets.filter { it.exerciseId == exerciseId }
        val since = currentRange.days?.let { currentTimeMillis() - it * 86_400_000L }
        ExerciseDetailUiState(
            exercise = exercise,
            records = exerciseRecords(mine),
            history = exerciseHistory(mine).filter { since == null || it.date >= since },
            metric = currentMetric,
            range = currentRange,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailUiState())

    fun selectMetric(value: ProgressMetric) {
        metric.value = value
    }

    fun selectRange(value: TimeRange) {
        range.value = value
    }
}
