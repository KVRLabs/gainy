package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.core.currentTimeMillis
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.data.timer.RestTimer
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.WorkoutExercise
import com.kvrae.gainy.domain.usecase.supersetLabels
import com.kvrae.gainy.presentation.common.SupersetLabel
import com.kvrae.gainy.presentation.common.formatDuration
import com.kvrae.gainy.presentation.exercises.ExercisesViewModel
import com.kvrae.gainy.presentation.routines.ExercisePickerDialog
import com.kvrae.gainy.presentation.settings.REST_PRESETS
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    state: WorkoutUiState,
    pickerViewModel: ExercisesViewModel,
    restTimer: RestTimer,
    onBack: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateExerciseNotes: (String, String) -> Unit,
    setActions: SetActions,
    onAddSet: (String) -> Unit,
    onRestChange: (String, Int) -> Unit,
    onSupersetWithNext: (String) -> Unit,
    onRemoveFromSuperset: (String) -> Unit,
    onAddExercise: (Exercise) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onFinishWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
) {
    val activeWorkout = state.activeWorkout
    val restState by restTimer.state.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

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

    if (showFinishDialog) {
        val unchecked = activeWorkout.exercises.sumOf { e -> e.sets.count { !it.isCompleted } }
        val checked = activeWorkout.exercises.sumOf { e -> e.sets.count { it.isCompleted } }
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Finish workout?") },
            text = {
                Text(
                    if (checked == 0) "No sets are checked off, so this workout will be saved without any sets."
                    else "$unchecked unchecked sets will be discarded. Checked sets are saved."
                )
            },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; onFinishWorkout() }) { Text("Finish") }
            },
            dismissButton = { TextButton(onClick = { showFinishDialog = false }) { Text("Keep going") } },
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

    // Text fields keep local state; writes go to the database in the background.
    var workoutNotes by remember(activeWorkout.id) { mutableStateOf(activeWorkout.notes) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item {
                val allSets = activeWorkout.exercises.flatMap { it.sets }
                WorkoutSessionHeader(
                    title = activeWorkout.title,
                    progress = "${allSets.count { it.isCompleted }}/${allSets.size} sets done",
                    elapsedSeconds = elapsedSeconds,
                    onStartRest = {
                        val last = activeWorkout.exercises.lastOrNull { e -> e.sets.any { it.isCompleted } }
                            ?: activeWorkout.exercises.firstOrNull()
                        restTimer.start(last?.restSeconds ?: 90, last?.exercise?.name ?: "Rest")
                    }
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
            val supersets = supersetLabels(activeWorkout.exercises.map { it.supersetGroup })
            itemsIndexed(activeWorkout.exercises, key = { _, entry -> entry.id }) { index, entry ->
                var notes by remember(entry.id) { mutableStateOf(entry.notes) }
                ExerciseSessionCard(
                    entry = entry,
                    supersetLabel = supersets[index],
                    canSupersetWithNext = index < activeWorkout.exercises.lastIndex,
                    onSupersetWithNext = { onSupersetWithNext(entry.id) },
                    onRemoveFromSuperset = { onRemoveFromSuperset(entry.id) },
                    notes = notes,
                    onUpdateNotes = { notes = it; onUpdateExerciseNotes(entry.id, it) },
                    setActions = setActions,
                    onAddSet = { onAddSet(entry.id) },
                    onRestChange = { onRestChange(entry.id, it) },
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

        restState?.let {
            Spacer(Modifier.height(8.dp))
            RestTimerBar(state = it, timer = restTimer)
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                val anyUnchecked = activeWorkout.exercises.any { e -> e.sets.any { !it.isCompleted } }
                if (anyUnchecked) showFinishDialog = true else onFinishWorkout()
            }) { Text("Finish") }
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
    progress: String,
    elapsedSeconds: Int,
    onStartRest: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Workout timer: ${formatDuration(elapsedSeconds)} • $progress")
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onStartRest) {
                Icon(Icons.Default.Timer, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Start rest timer")
            }
        }
    }
}

@Composable
private fun ExerciseSessionCard(
    entry: WorkoutExercise,
    supersetLabel: String?,
    canSupersetWithNext: Boolean,
    onSupersetWithNext: () -> Unit,
    onRemoveFromSuperset: () -> Unit,
    notes: String,
    onUpdateNotes: (String) -> Unit,
    setActions: SetActions,
    onAddSet: () -> Unit,
    onRestChange: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var confirmRemove by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var restMenuOpen by remember { mutableStateOf(false) }
    var showNotes by remember(entry.id) { mutableStateOf(entry.notes.isNotBlank()) }
    var showPlates by remember { mutableStateOf(false) }

    if (showPlates) {
        val nextSet = entry.sets.firstOrNull { !it.isCompleted } ?: entry.sets.lastOrNull()
        PlateCalculatorDialog(initialKg = nextSet?.weight ?: 0.0, onDismiss = { showPlates = false })
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${entry.exercise.name}?") },
            text = { Text("Its sets will be deleted from this workout.") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; onRemove() }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                Column(Modifier.weight(1f)) {
                    if (supersetLabel != null) SupersetLabel(supersetLabel)
                    Text(
                        entry.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box {
                    TextButton(onClick = { restMenuOpen = true }) {
                        Icon(Icons.Default.Timer, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(formatDuration(entry.restSeconds))
                    }
                    DropdownMenu(expanded = restMenuOpen, onDismissRequest = { restMenuOpen = false }) {
                        REST_PRESETS.forEach { seconds ->
                            DropdownMenuItem(
                                text = { Text("Rest ${formatDuration(seconds)}") },
                                onClick = { onRestChange(seconds); restMenuOpen = false }
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Exercise options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Plate calculator") },
                            onClick = { showPlates = true; menuOpen = false }
                        )
                        DropdownMenuItem(
                            text = { Text(if (showNotes) "Hide notes" else "Add notes") },
                            onClick = { showNotes = !showNotes; menuOpen = false }
                        )
                        if (supersetLabel != null) {
                            DropdownMenuItem(
                                text = { Text("Remove from superset") },
                                onClick = { onRemoveFromSuperset(); menuOpen = false }
                            )
                        } else if (canSupersetWithNext) {
                            DropdownMenuItem(
                                text = { Text("Superset with next") },
                                onClick = { onSupersetWithNext(); menuOpen = false }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Remove exercise") },
                            onClick = {
                                menuOpen = false
                                if (entry.sets.none { it.isCompleted }) onRemove() else confirmRemove = true
                            }
                        )
                    }
                }
            }
            if (showNotes) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Exercise notes") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
            Column(Modifier.padding(horizontal = 8.dp)) {
                SetTableHeader()
                val labels = setLabels(entry.sets)
                // Line up "previous" by working-set order, warm-ups with warm-ups.
                val previousWarmups = entry.previousSets.filter { it.type == SetType.WARMUP }
                val previousWorking = entry.previousSets.filter { it.type != SetType.WARMUP }
                var warmupIndex = 0
                var workingIndex = 0
                entry.sets.forEachIndexed { index, set ->
                    val previous = if (set.type == SetType.WARMUP) {
                        previousWarmups.getOrNull(warmupIndex++)
                    } else {
                        previousWorking.getOrNull(workingIndex++)
                    }
                    key(set.id) {
                        SetRow(set = set, label = labels[index], previous = previous, actions = setActions)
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
