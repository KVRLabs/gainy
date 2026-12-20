package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.WorkoutExercise
import com.kvrae.gainy.domain.model.WorkoutSet
import com.kvrae.gainy.presentation.common.formatDuration
import com.kvrae.gainy.presentation.common.formatWeight
import com.kvrae.gainy.presentation.exercises.ExercisesViewModel
import com.kvrae.gainy.presentation.routines.ExercisePickerDialog
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    state: WorkoutUiState,
    pickerViewModel: ExercisesViewModel,
    onBack: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateExerciseNotes: (String, String) -> Unit,
    onLogSet: (String, Int, Double, Boolean) -> Unit,
    onDeleteSet: (String) -> Unit,
    onAddExercise: (Exercise) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onFinishWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
) {
    val activeWorkout = state.activeWorkout
    var restSeconds by remember { mutableIntStateOf(60) }
    var isRestRunning by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isRestRunning) {
        while (isRestRunning) {
            delay(1000L)
            restSeconds -= 1
            if (restSeconds <= 0) {
                isRestRunning = false
                restSeconds = 60
            }
        }
    }

    if (activeWorkout == null) {
        EmptyWorkoutState(onBack)
        return
    }

    if (showPicker) {
        // Exercises already in the workout show as checked; tapping one adds another entry for it.
        ExercisePickerDialog(
            pickerViewModel = pickerViewModel,
            selectedIds = activeWorkout.exercises.map { it.exercise.id }.toSet(),
            onToggle = { onAddExercise(it); showPicker = false },
            onDismiss = { showPicker = false },
            title = "Add exercise",
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard workout?") },
            text = { Text("All sets logged in this workout will be deleted.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDiscardWorkout() }) { Text("Discard") }
            },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text("Keep") } },
        )
    }

    // Elapsed time is derived from the persisted start time, so it survives restarts.
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeWorkout.id) {
        while (true) {
            elapsedSeconds = ((currentTimeMillis() - activeWorkout.startedAt) / 1000).toInt().coerceAtLeast(0)
            delay(1000L)
        }
    }

    val exerciseInputs = remember { mutableStateMapOf<String, ExerciseInputState>() }
    // Text fields keep local state; writes go to the database in the background.
    var workoutNotes by remember(activeWorkout.id) { mutableStateOf(activeWorkout.notes) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item {
                WorkoutSessionHeader(
                    title = activeWorkout.title,
                    elapsedSeconds = elapsedSeconds,
                    restSeconds = restSeconds,
                    isRestRunning = isRestRunning,
                    onToggleRest = { isRestRunning = !isRestRunning },
                    onResetRest = { isRestRunning = false; restSeconds = 60 }
                )
            }
            item {
                OutlinedTextField(
                    value = workoutNotes,
                    onValueChange = { workoutNotes = it; onUpdateNotes(it) },
                    label = { Text("Workout notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(activeWorkout.exercises, key = { it.id }) { entry ->
                val input = exerciseInputs.getOrPut(entry.id) { ExerciseInputState() }
                var notes by remember(entry.id) { mutableStateOf(entry.notes) }
                ExerciseSessionCard(
                    entry = entry,
                    notes = notes,
                    onUpdateNotes = { notes = it; onUpdateExerciseNotes(entry.id, it) },
                    inputState = input,
                    onLogSet = { reps, weight, isWarmup -> onLogSet(entry.id, reps, weight, isWarmup) },
                    onDeleteSet = onDeleteSet,
                    onRemove = { onRemoveExercise(entry.id) },
                )
            }
            item {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add exercise")
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onFinishWorkout) { Text("Finish") }
            OutlinedButton(onClick = onBack) { Text("Minimize") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showDiscardDialog = true }) {
                Text("Discard", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EmptyWorkoutState(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
        Text("No active workout", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Start a routine or an empty workout from Home to log lifts and notes.")
        Spacer(Modifier.height(12.dp))
        Button(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun WorkoutSessionHeader(
    title: String,
    elapsedSeconds: Int,
    restSeconds: Int,
    isRestRunning: Boolean,
    onToggleRest: () -> Unit,
    onResetRest: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Workout timer: ${formatDuration(elapsedSeconds)}")
            Spacer(Modifier.height(8.dp))
            Text("Rest timer: ${formatDuration(restSeconds)}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onToggleRest) { Text(if (isRestRunning) "Pause rest" else "Start rest") }
                OutlinedButton(onClick = onResetRest) { Text("Reset rest") }
            }
        }
    }
}

@Composable
private fun ExerciseSessionCard(
    entry: WorkoutExercise,
    notes: String,
    onUpdateNotes: (String) -> Unit,
    inputState: ExerciseInputState,
    onLogSet: (Int, Double, Boolean) -> Unit,
    onDeleteSet: (String) -> Unit,
    onRemove: () -> Unit,
) {
    var confirmRemove by remember { mutableStateOf(false) }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${entry.exercise.name}?") },
            text = { Text("Its ${entry.sets.size} logged sets will be deleted from this workout.") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; onRemove() }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { if (entry.sets.isEmpty()) onRemove() else confirmRemove = true }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove exercise")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = onUpdateNotes,
                label = { Text("Exercise notes") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputState.reps,
                    onValueChange = { inputState.reps = it },
                    label = { Text("Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = inputState.weight,
                    onValueChange = { inputState.weight = it },
                    label = { Text("Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = inputState.isWarmup, onCheckedChange = { inputState.isWarmup = it })
                    Text("Warm-up")
                }
                Button(
                    onClick = {
                        val repsCount = inputState.reps.toIntOrNull() ?: 0
                        val weightValue = inputState.weight.replace(',', '.').toDoubleOrNull() ?: 0.0
                        onLogSet(repsCount, weightValue, inputState.isWarmup)
                    },
                    enabled = (inputState.reps.toIntOrNull() ?: 0) > 0
                ) { Text("Log set") }
            }
            if (entry.sets.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Logged sets: ${entry.sets.size}", style = MaterialTheme.typography.bodyMedium)
                entry.sets.forEachIndexed { index, set ->
                    LoggedSetRow(index + 1, set, onDelete = { onDeleteSet(set.id) })
                }
            }
        }
    }
}

@Composable
private fun LoggedSetRow(number: Int, set: WorkoutSet, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$number. ${set.reps} reps @ ${formatWeight(set.weight)} kg" +
                if (set.type == SetType.WARMUP) " (warm-up)" else "",
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete set $number") }
    }
}

class ExerciseInputState {
    var reps by mutableStateOf("10")
    var weight by mutableStateOf("0")
    var isWarmup by mutableStateOf(false)
}
