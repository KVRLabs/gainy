package com.kvrae.gainy.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.presentation.charts.ChartBar
import com.kvrae.gainy.presentation.charts.ChartCard
import com.kvrae.gainy.presentation.charts.ColumnChart
import com.kvrae.gainy.presentation.charts.HorizontalBars
import com.kvrae.gainy.domain.model.BodyMeasurement
import com.kvrae.gainy.domain.usecase.roundTenth
import com.kvrae.gainy.presentation.body.display
import com.kvrae.gainy.presentation.body.format
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.formatDate
import com.kvrae.gainy.presentation.common.formatNumber
import com.kvrae.gainy.presentation.exercises.titleCase
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

@Composable
fun ProgressScreen(viewModel: ProgressViewModel, onOpenBody: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("This week", "${state.workoutsThisWeek}", "workouts", Modifier.weight(1f))
            StatTile("Streak", "${state.weeklyStreak}", if (state.weeklyStreak == 1) "week" else "weeks", Modifier.weight(1f))
            StatTile("Total", "${state.totalWorkouts}", "workouts", Modifier.weight(1f))
        }
        WorkoutCalendar(state, viewModel)
        ThisWeekByMuscle(state)
        WeeklySetsChart(state, viewModel)
        BodyCard(state.recentBodyWeights, onOpenBody)
    }
}

@Composable
private fun StatTile(label: String, value: String, unit: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(unit, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

@Composable
private fun WorkoutCalendar(state: ProgressUiState, viewModel: ProgressViewModel) {
    val month = state.month ?: return
    val firstWeekday = month.dayOfWeek.isoDayNumber // 1 = Monday
    val daysInMonth = month.plus(1, DateTimeUnit.MONTH).plus(-1, DateTimeUnit.DAY).day
    val trained = (1..daysInMonth).count { LocalDate(month.year, month.month, it) in state.workoutDays }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::showPreviousMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${monthNames[month.month.ordinal]} ${month.year}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("$trained workout days", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = viewModel::showNextMonth) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }
            Row {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            val cells = (firstWeekday - 1) + daysInMonth
            (0 until (cells + 6) / 7).forEach { week ->
                Row {
                    (0 until 7).forEach { column ->
                        val day = week * 7 + column - (firstWeekday - 1) + 1
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (day in 1..daysInMonth) {
                                val date = LocalDate(month.year, month.month, day)
                                CalendarDay(day, trained = date in state.workoutDays, isToday = date == state.today)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(day: Int, trained: Boolean, isToday: Boolean) {
    val background = when {
        trained -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.surfaceVariant
        else -> null
    }
    Box(
        Modifier
            .fillMaxSize()
            .let { if (background != null) it.background(background, CircleShape) else it }
            .semantics { contentDescription = if (trained) "Day $day, workout" else "Day $day" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$day",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (trained) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ThisWeekByMuscle(state: ProgressUiState) {
    val thisWeek = state.weeks.lastOrNull()?.setsByMuscle.orEmpty()
    val bars = thisWeek.entries.sortedByDescending { it.value }.map {
        ChartBar(label = it.key.titleCase(), value = it.value.toDouble(), valueLabel = "${it.value}")
    }
    ChartCard(
        title = "Sets per muscle this week",
        subtitle = "Working sets, by primary muscle",
        tableRows = bars.map { it.label to it.valueLabel },
    ) {
        HorizontalBars(bars)
    }
}

@Composable
private fun WeeklySetsChart(state: ProgressUiState, viewModel: ProgressViewModel) {
    val muscle = state.selectedMuscle
    val bars = state.weeks.map { week ->
        val sets = if (muscle == null) week.setsByMuscle.values.sum() else week.setsByMuscle[muscle] ?: 0
        val start = LocalDate.fromEpochDays(week.weekStartEpochDay.toInt())
        val label = formatDate(start.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds())
        ChartBar(label = label, value = sets.toDouble(), valueLabel = "$sets sets", tooltipLabel = "Week of $label")
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        FilterChip(selected = muscle == null, onClick = { viewModel.selectMuscle(null) }, label = { Text("All muscles") })
        state.muscles.forEach { name ->
            FilterChip(
                selected = muscle == name,
                onClick = { viewModel.selectMuscle(name) },
                label = { Text(name.titleCase()) },
            )
        }
    }
    ChartCard(
        title = "Weekly sets${muscle?.let { " • ${it.titleCase()}" } ?: ""}",
        subtitle = "Last ${state.weeks.size} weeks",
        tableRows = if (bars.all { it.value == 0.0 }) emptyList() else bars.reversed().map { it.tooltipLabel to it.valueLabel },
    ) {
        ColumnChart(bars)
    }
}

@Composable
private fun BodyCard(recent: List<BodyMeasurement>, onOpen: () -> Unit) {
    val unit = LocalWeightUnit.current
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Body", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val latest = recent.firstOrNull()
                if (latest == null) {
                    Text("Track body weight, body fat and measurements.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        "Body weight ${latest.type.format(latest.value, unit)} • ${formatDate(latest.date)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    recent.getOrNull(1)?.let { previous ->
                        val delta = latest.type.display(latest.value, unit) - latest.type.display(previous.value, unit)
                        val sign = if (delta > 0) "+" else if (delta < 0) "−" else "±"
                        Text(
                            "$sign${formatNumber(roundTenth(kotlin.math.abs(delta)))} ${unit.label} since ${formatDate(previous.date)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open body measurements")
        }
    }
}
