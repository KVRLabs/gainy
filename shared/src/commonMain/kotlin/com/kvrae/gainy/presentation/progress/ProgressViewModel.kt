package com.kvrae.gainy.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.domain.model.BodyMeasurement
import com.kvrae.gainy.domain.model.MeasurementType
import com.kvrae.gainy.domain.model.WeeklyMuscleSets
import com.kvrae.gainy.domain.repository.BodyMeasurementRepository
import com.kvrae.gainy.domain.repository.WorkoutRepository
import com.kvrae.gainy.domain.usecase.localDate
import com.kvrae.gainy.domain.usecase.weekStart
import com.kvrae.gainy.domain.usecase.weeklyMuscleSets
import com.kvrae.gainy.domain.usecase.weeklyStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

data class ProgressUiState(
    val isLoading: Boolean = true,
    val workoutsThisWeek: Int = 0,
    val weeklyStreak: Int = 0,
    val totalWorkouts: Int = 0,
    /** First day of the month shown in the calendar. */
    val month: LocalDate? = null,
    val today: LocalDate? = null,
    val workoutDays: Set<LocalDate> = emptySet(),
    val weeks: List<WeeklyMuscleSets> = emptyList(),
    /** Muscles ordered by sets in the shown weeks, most first. */
    val muscles: List<String> = emptyList(),
    val selectedMuscle: String? = null,
    /** Latest two body-weight entries (newest first), for the Body card. */
    val recentBodyWeights: List<BodyMeasurement> = emptyList(),
)

class ProgressViewModel(
    workouts: WorkoutRepository,
    body: BodyMeasurementRepository,
) : ViewModel() {
    private val timeZone = TimeZone.currentSystemDefault()
    private val today = localDate(currentTimeMillis(), timeZone)
    private val month = MutableStateFlow(LocalDate(today.year, today.month, 1))
    private val selectedMuscle = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProgressUiState> = combine(
        workouts.observeHistory(),
        workouts.observeLoggedSets(),
        month,
        selectedMuscle,
        body.observeMeasurements(),
    ) { history, sets, currentMonth, muscle, measurements ->
        val dates = history.map { it.startedAt }
        val weeks = weeklyMuscleSets(sets, weeks = WEEKS, today = today, timeZone = timeZone)
        val muscles = weeks.flatMap { it.setsByMuscle.entries }
            .groupBy({ it.key }, { it.value })
            .mapValues { it.value.sum() }
            .entries.sortedByDescending { it.value }
            .map { it.key }
        ProgressUiState(
            isLoading = false,
            workoutsThisWeek = dates.count { weekStart(localDate(it, timeZone)) == weekStart(today) },
            weeklyStreak = weeklyStreak(dates, today, timeZone),
            totalWorkouts = history.size,
            month = currentMonth,
            today = today,
            workoutDays = dates.map { localDate(it, timeZone) }.toSet(),
            weeks = weeks,
            muscles = muscles,
            selectedMuscle = muscle?.takeIf { it in muscles },
            recentBodyWeights = measurements.filter { it.type == MeasurementType.BODY_WEIGHT }.takeLast(2).reversed(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    fun showPreviousMonth() {
        month.value = month.value.plus(-1, DateTimeUnit.MONTH)
    }

    fun showNextMonth() {
        month.value = month.value.plus(1, DateTimeUnit.MONTH)
    }

    fun selectMuscle(muscle: String?) {
        selectedMuscle.value = muscle
    }

    private companion object {
        const val WEEKS = 8
    }
}
