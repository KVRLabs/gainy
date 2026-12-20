package com.kvrae.gainy.presentation.routines

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kvrae.gainy.presentation.workout.WorkoutUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    state: WorkoutUiState,
    onBack: () -> Unit,
    onCreateTemplate: (String, String, List<String>) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    val showCreateDialog = remember { mutableStateOf(false) }

    if (showCreateDialog.value) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog.value = false },
            onConfirm = { name, desc, exercises ->
                onCreateTemplate(name, desc, exercises)
                showCreateDialog.value = false
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            Spacer(Modifier.weight(1f))
            Button(onClick = { showCreateDialog.value = true }) { Text("New") }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.routines) { template ->
                RoutineListItem(template.name, template.description, template.exercises.size) {
                    onDeleteTemplate(template.id)
                }
            }
        }
    }
}

@Composable
private fun RoutineListItem(
    name: String,
    description: String,
    exerciseCount: Int,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (description.isNotBlank()) Text(description)
            Text("$exerciseCount exercises")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<String>) -> Unit
) {
    val routineName = remember { mutableStateOf("") }
    val description = remember { mutableStateOf("") }
    val exerciseInput = remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.medium) {
            Column(Modifier.padding(16.dp)) {
                Text("Create routine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = routineName.value,
                    onValueChange = { routineName.value = it },
                    label = { Text("Routine name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description.value,
                    onValueChange = { description.value = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = exerciseInput.value,
                    onValueChange = { exerciseInput.value = it },
                    label = { Text("Exercises (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val exercises = exerciseInput.value.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        onConfirm(routineName.value, description.value, exercises)
                    }) { Text("Save") }
                }
            }
        }
    }
}
