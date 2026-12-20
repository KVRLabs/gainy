package com.kvrae.gainy.presentation.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.Routine
import com.kvrae.gainy.presentation.common.RoutineCard
import com.kvrae.gainy.presentation.workout.WorkoutUiState

@Composable
fun RoutinesScreen(
    state: WorkoutUiState,
    onNewRoutine: () -> Unit,
    onEditRoutine: (Routine) -> Unit,
    onStartWorkout: (Routine) -> Unit,
    onDeleteRoutine: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${state.routines.size} routines", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Button(onClick = onNewRoutine) { Text("New routine") }
        }
        Spacer(Modifier.height(16.dp))
        if (state.routines.isEmpty()) {
            Text("No routines yet. Create one to start training from a plan.")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.routines, key = { it.id }) { routine ->
                RoutineCard(
                    template = routine,
                    onStartWorkout = onStartWorkout,
                    onDeleteTemplate = onDeleteRoutine,
                    onEditTemplate = { onEditRoutine(routine) },
                )
            }
        }
    }
}
