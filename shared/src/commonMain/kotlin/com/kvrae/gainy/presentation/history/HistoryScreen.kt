package com.kvrae.gainy.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.presentation.common.PrBadge
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.presentation.common.formatDate
import com.kvrae.gainy.presentation.common.asWeight
import kotlin.math.roundToLong

@Composable
fun HistoryScreen(
    history: List<Workout>,
    prsByWorkout: Map<String, Map<String, Set<RecordType>>>,
    onOpenWorkout: (Workout) -> Unit,
    onDeleteWorkout: (String) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Workout?>(null) }

    pendingDelete?.let { workout ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete workout?") },
            text = { Text("\"${workout.title}\" on ${formatDate(workout.startedAt)} and its sets will be removed.") },
            confirmButton = {
                TextButton(onClick = { onDeleteWorkout(workout.id); pendingDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }

    if (history.isEmpty()) {
        Text(
            "No completed workouts yet. Finish a session to build your history.",
            modifier = Modifier.padding(16.dp),
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
    ) {
        items(history, key = { it.id }) { workout ->
            WorkoutHistoryCard(workout, prCount = prsByWorkout[workout.id]?.values?.sumOf { it.size } ?: 0, onClick = { onOpenWorkout(workout) }, onDelete = { pendingDelete = workout })
        }
    }
}

@Composable
private fun WorkoutHistoryCard(workout: Workout, prCount: Int, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(workout.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${formatDate(workout.startedAt)} • ${workout.durationSeconds / 60} min • " +
                            "${workout.totalVolume().asWeight()} volume",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete workout") }
            }
            if (prCount > 0) PrBadge(if (prCount == 1) "1 PR" else "$prCount PRs")
            if (workout.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(workout.notes, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            workout.exercises.forEach { entry ->
                val working = entry.sets.filter { it.type != SetType.WARMUP }
                val best = working.maxByOrNull { it.weight }
                val bestWeight = best?.weight?.asWeight()
                val summary = buildString {
                    append("${working.size} sets")
                    if (best != null) append(" • best $bestWeight × ${best.reps}")
                }
                Text("${entry.exercise.name}: $summary", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Total weight moved in working sets (warm-ups excluded). */
fun Workout.totalVolume(): Double = exercises
    .flatMap { it.sets }
    .filter { it.type != SetType.WARMUP }
    .sumOf { it.weight * it.reps }
    .let { (it * 10).roundToLong() / 10.0 }
