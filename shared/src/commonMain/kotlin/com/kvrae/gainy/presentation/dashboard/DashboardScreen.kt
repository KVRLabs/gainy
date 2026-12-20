package com.kvrae.gainy.presentation.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.WorkoutTemplate
import com.kvrae.gainy.domain.model.WorkoutUiState
import com.kvrae.gainy.presentation.common.RoutineCard
import com.kvrae.gainy.presentation.common.formatDate

@Composable
fun DashboardScreen(
    state: WorkoutUiState,
    onCreateTemplate: () -> Unit,
    onOpenRoutines: () -> Unit,
    onStartWorkout: (WorkoutTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WelcomeCard(onCreateTemplate, onOpenRoutines)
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
                onEditTemplate = onOpenRoutines
            )
        }

        item {
            RecentHistoryCard(state)
        }
    }
}

@Composable
private fun WelcomeCard(onCreateTemplate: () -> Unit, onOpenRoutines: () -> Unit) {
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
                OutlinedButton(onClick = onOpenRoutines) { Text("Browse routines") }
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
                Text("${record.exerciseName}: ${record.weight} kg x ${record.reps} reps")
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
