package com.kvrae.gainy.presentation.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.ExerciseRecords
import com.kvrae.gainy.domain.model.ExerciseSessionPoint
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.usecase.kgTo
import com.kvrae.gainy.presentation.charts.ChartCard
import com.kvrae.gainy.presentation.charts.ChartPoint
import com.kvrae.gainy.presentation.charts.LineChart
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.formatDate
import com.kvrae.gainy.presentation.common.formatWeight

@Composable
fun ExerciseDetailScreen(viewModel: ExerciseDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exercise = state.exercise

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(exercise?.name.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (exercise == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.records?.takeIf { it.totalSets > 0 }?.let { RecordsCard(it) }
            ProgressChart(state, viewModel)
            AboutExercise(exercise)
        }
    }
}

@Composable
private fun RecordsCard(records: ExerciseRecords) {
    val unit = LocalWeightUnit.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Personal records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            RecordType.entries.forEach { type ->
                records.records[type]?.let { record ->
                    RecordRow(type.label, formatWeight(record.value, unit), "${formatWeight(record.weight, unit)} × ${record.reps} • ${formatDate(record.date)}")
                }
            }
            if (records.bestSessionVolume > 0) {
                RecordRow("Best session volume", formatWeight(records.bestSessionVolume, unit), null)
            }
            if (records.repRecords.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Rep records", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                records.repRecords.forEach { record ->
                    RecordRow("${record.reps} rep${if (record.reps > 1) "s" else ""}", formatWeight(record.weight, unit), formatDate(record.date))
                }
            }
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String, detail: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProgressChart(state: ExerciseDetailUiState, viewModel: ExerciseDetailViewModel) {
    val unit = LocalWeightUnit.current
    val points = state.history.map { point ->
        val kg = metricValue(point, state.metric)
        ChartPoint(
            x = point.date.toDouble(),
            y = kgTo(unit, kg),
            xLabel = formatDate(point.date),
            yLabel = formatWeight(kg, unit),
        )
    }
    // Filters sit in one row above the chart they control.
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        ProgressMetric.entries.forEach { metric ->
            FilterChip(
                selected = state.metric == metric,
                onClick = { viewModel.selectMetric(metric) },
                label = { Text(metric.label) },
            )
        }
        Spacer(Modifier.width(8.dp))
        TimeRange.entries.forEach { range ->
            FilterChip(
                selected = state.range == range,
                onClick = { viewModel.selectRange(range) },
                label = { Text(range.label) },
            )
        }
    }
    ChartCard(
        title = chartTitle(state.metric, unit),
        subtitle = "Per workout • ${points.size} sessions",
        tableRows = points.reversed().map { it.xLabel to it.yLabel },
    ) {
        LineChart(points)
    }
}

private fun metricValue(point: ExerciseSessionPoint, metric: ProgressMetric): Double = when (metric) {
    ProgressMetric.ONE_REP_MAX -> point.bestOneRepMax
    ProgressMetric.TOP_WEIGHT -> point.topWeight
    ProgressMetric.VOLUME -> point.volume
}

private fun chartTitle(metric: ProgressMetric, unit: WeightUnit) = when (metric) {
    ProgressMetric.ONE_REP_MAX -> "Estimated 1RM (${unit.label})"
    ProgressMetric.TOP_WEIGHT -> "Heaviest set (${unit.label})"
    ProgressMetric.VOLUME -> "Volume (${unit.label})"
}

@Composable
private fun AboutExercise(exercise: Exercise) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("About", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            DetailRow("Primary muscles", exercise.primaryMuscles.joinToString { it.titleCase() })
            DetailRow("Secondary muscles", exercise.secondaryMuscles.joinToString { it.titleCase() })
            DetailRow("Equipment", exercise.equipment?.titleCase())
            DetailRow("Category", exercise.category.titleCase())
            DetailRow("Level", exercise.level?.titleCase())
            DetailRow("Mechanic", exercise.mechanic?.titleCase())
            if (exercise.instructions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Instructions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                exercise.instructions.forEachIndexed { index, step ->
                    Text("${index + 1}. $step", modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row {
        Text("$label: ", fontWeight = FontWeight.SemiBold)
        Text(value)
    }
}
