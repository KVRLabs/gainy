package com.kvrae.gainy.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.domain.model.RecordType
import com.kvrae.gainy.domain.model.Workout
import com.kvrae.gainy.domain.model.WorkoutExercise
import com.kvrae.gainy.presentation.common.PrBadge
import com.kvrae.gainy.presentation.common.asWeight
import com.kvrae.gainy.presentation.common.formatDate
import com.kvrae.gainy.presentation.workout.SetActions
import com.kvrae.gainy.presentation.workout.SetRow
import com.kvrae.gainy.presentation.workout.SetTableHeader
import com.kvrae.gainy.presentation.workout.setLabels

@Composable
fun WorkoutDetailScreen(viewModel: WorkoutDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text(
                "Workout",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (state is WorkoutDetailUiState.Loaded) DeleteWorkoutButton(onConfirm = viewModel::deleteWorkout)
        }
        when (val current = state) {
            WorkoutDetailUiState.Loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            WorkoutDetailUiState.Deleted -> LaunchedEffect(Unit) { onBack() }
            is WorkoutDetailUiState.Loaded -> WorkoutDetailContent(current.workout, current.prs, viewModel)
        }
    }
}

@Composable
private fun WorkoutDetailContent(
    workout: Workout,
    prs: Map<String, Set<RecordType>>,
    viewModel: WorkoutDetailViewModel,
) {
    var title by remember(workout.id) { mutableStateOf(workout.title) }
    var notes by remember(workout.id) { mutableStateOf(workout.notes) }
    val setActions = remember(viewModel) {
        SetActions(
            onValuesChange = viewModel::updateSet,
            onTypeChange = viewModel::setSetType,
            onRpeChange = viewModel::setSetRpe,
            onToggleCompleted = {},
            onDelete = viewModel::deleteSet,
        )
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; viewModel.updateDetails(it, notes) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                "${formatDate(workout.startedAt)} • ${workout.durationSeconds / 60} min • " +
                    "${workout.totalVolume().asWeight()} volume",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it; viewModel.updateDetails(title, it) },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(workout.exercises, key = { it.id }) { entry ->
            HistoryExerciseCard(
                entry = entry,
                records = prs[entry.exercise.id].orEmpty(),
                setActions = setActions,
                onAddSet = { viewModel.addSet(entry.id) },
                onRemove = { viewModel.removeExercise(entry.id) },
            )
        }
    }
}

@Composable
private fun HistoryExerciseCard(
    entry: WorkoutExercise,
    records: Set<RecordType>,
    setActions: SetActions,
    onAddSet: () -> Unit,
    onRemove: () -> Unit,
) {
    var confirmRemove by remember { mutableStateOf(false) }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${entry.exercise.name}?") },
            text = { Text("Its ${entry.sets.size} sets will be deleted from this workout.") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; onRemove() }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (records.isNotEmpty()) {
                        PrBadge(RecordType.entries.filter { it in records }.joinToString { it.label })
                    }
                }
                IconButton(onClick = { confirmRemove = true }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove exercise")
                }
            }
            Column(Modifier.padding(horizontal = 8.dp)) {
                SetTableHeader(showCheck = false)
                val labels = setLabels(entry.sets)
                entry.sets.forEachIndexed { index, set ->
                    key(set.id) {
                        SetRow(set = set, label = labels[index], previous = null, actions = setActions, showCheck = false)
                    }
                }
            }
            TextButton(onClick = onAddSet, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add set")
            }
        }
    }
}

@Composable
private fun DeleteWorkoutButton(onConfirm: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete workout?") },
            text = { Text("This workout and all its sets will be removed.") },
            confirmButton = { TextButton(onClick = { confirm = false; onConfirm() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
    IconButton(onClick = { confirm = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete workout") }
}
