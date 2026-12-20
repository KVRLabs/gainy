package com.kvrae.gainy.presentation.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.presentation.workout.WorkoutUiState
import com.kvrae.gainy.presentation.common.RoutineCard
import com.kvrae.gainy.presentation.common.asWeight
import com.kvrae.gainy.presentation.common.formatDate

@Composable
fun DashboardScreen(
    state: WorkoutUiState,
    onCreateTemplate: () -> Unit,
    onEditRoutine: (Routine) -> Unit,
    onStartWorkout: (Routine) -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val activeWorkout = state.activeWorkout
        item {
            if (activeWorkout != null) {
                ActiveWorkoutCard(
                    title = activeWorkout.title,
                    exerciseCount = activeWorkout.exercises.size,
                    onResume = onResumeWorkout
                )
            } else {
                WelcomeCard(onCreateTemplate, onStartEmptyWorkout)
            }
        }

        item {
            Text("Active focus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (state.personalRecords.isNotEmpty()) {
            item {
                PersonalRecordsCard(state)
            }
        }

        item {
            Text("Templates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(state.routines) { template ->
            RoutineCard(
                template = template,
                onStartWorkout = onStartWorkout,
                onDeleteTemplate = onDeleteTemplate,
                onEditTemplate = { onEditRoutine(template) }
            )
        }

        item {
            RecentHistoryCard(state)
        }
    }
}

@Composable
private fun ActiveWorkoutCard(title: String, exerciseCount: Int, onResume: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Workout in progress", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("$title • $exerciseCount exercises")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onResume) { Text("Resume workout") }
        }
    }
}

@Composable
private fun WelcomeCard(onCreateTemplate: () -> Unit, onStartEmptyWorkout: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Today", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Local-first training tracker designed for routines, sessions, notes and PRs.")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onCreateTemplate) { Text("Create routine") }
                OutlinedButton(onClick = onStartEmptyWorkout) { Text("Empty workout") }
            }
        }
    }
}

@Composable
private fun PersonalRecordsCard(state: WorkoutUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Latest PRs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            state.personalRecords.take(3).forEach { record ->
                Text("${record.exerciseName}: ${record.weight.asWeight()} × ${record.reps} (e1RM ${record.estimated1RM.asWeight()})")
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun RecentHistoryCard(state: WorkoutUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Recent history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (state.history.isEmpty()) {
                Text("No completed workouts yet — finish a session to build history.")
            } else {
                state.history.take(3).forEach { session ->
                    Text("${formatDate(session.startedAt)} • ${session.title} • ${session.durationSeconds / 60} min")
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}
