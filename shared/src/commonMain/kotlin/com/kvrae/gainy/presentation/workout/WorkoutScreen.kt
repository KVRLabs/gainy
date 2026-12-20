package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.WorkoutUiState
import com.kvrae.gainy.presentation.common.formatDuration
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    state: WorkoutUiState,
    onBack: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateExerciseNotes: (String, String) -> Unit,
    onLogSet: (String, Int, Double, Boolean) -> Unit,
    onFinishWorkout: (Long) -> Unit,
    onClear: () -> Unit
) {
    val activeWorkout = state.activeWorkout
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var restSeconds by remember { mutableIntStateOf(60) }
    var isRestRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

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
        EmptyWorkoutState(onBack, onClear)
        return
    }

    val exerciseInputs = remember { mutableStateMapOf<String, ExerciseInputState>() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        WorkoutSessionHeader(
            title = activeWorkout.title,
            elapsedSeconds = elapsedSeconds,
            isTimerRunning = isTimerRunning,
            onToggleTimer = { isTimerRunning = !isTimerRunning },
            onResetTimer = { isTimerRunning = false; elapsedSeconds = 0 },
            restSeconds = restSeconds,
            isRestRunning = isRestRunning,
            onToggleRest = { isRestRunning = !isRestRunning },
            onResetRest = { isRestRunning = false; restSeconds = 60 }
        )
        
        Spacer(Modifier.height(12.dp))
        
        OutlinedTextField(
            value = activeWorkout.notes,
            onValueChange = onUpdateNotes,
            label = { Text("Workout notes") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(Modifier.height(12.dp))
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            items(activeWorkout.exercises) { exercise ->
                val input = exerciseInputs.getOrPut(exercise.id) { ExerciseInputState() }
                ExerciseSessionCard(
                    exerciseName = exercise.name,
                    notes = exercise.notes,
                    onUpdateNotes = { onUpdateExerciseNotes(exercise.id, it) },
                    inputState = input,
                    onLogSet = { reps, weight, isWarmup -> onLogSet(exercise.id, reps, weight, isWarmup) },
                    loggedSets = exercise.sets.map { set ->
                        "${set.reps} reps @ ${set.weight} kg${if (set.isWarmup) " (warm-up)" else ""}"
                    }
                )
            }
        }
        
        Spacer(Modifier.height(12.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onFinishWorkout(elapsedSeconds.toLong()) }) { Text("Finish workout") }
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
    }
}

@Composable
private fun EmptyWorkoutState(onBack: () -> Unit, onClear: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
        Text("No active workout", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("Start a routine from the dashboard to log lifts and notes.")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onBack) { Text("Back to dashboard") }
            OutlinedButton(onClick = onClear) { Text("Dismiss") }
        }
    }
}

@Composable
private fun WorkoutSessionHeader(
    title: String,
    elapsedSeconds: Int,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onToggleTimer) { Text(if (isTimerRunning) "Pause" else "Start") }
                OutlinedButton(onClick = onResetTimer) { Text("Reset") }
            }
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
    exerciseName: String,
    notes: String,
    onUpdateNotes: (String) -> Unit,
    inputState: ExerciseInputState,
    onLogSet: (Int, Double, Boolean) -> Unit,
    loggedSets: List<String>
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(exerciseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = inputState.weight,
                    onValueChange = { inputState.weight = it },
                    label = { Text("Weight") },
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
                Button(onClick = {
                    val repsCount = inputState.reps.toIntOrNull() ?: 0
                    val weightValue = inputState.weight.toDoubleOrNull() ?: 0.0
                    onLogSet(repsCount, weightValue, inputState.isWarmup)
                }) { Text("Log set") }
            }
            if (loggedSets.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Logged sets: ${loggedSets.size}", style = MaterialTheme.typography.bodyMedium)
                loggedSets.forEach { set ->
                    Text("• $set")
                }
            }
        }
    }
}

class ExerciseInputState {
    var reps by mutableStateOf("10")
    var weight by mutableStateOf("0")
    var isWarmup by mutableStateOf(false)
}
