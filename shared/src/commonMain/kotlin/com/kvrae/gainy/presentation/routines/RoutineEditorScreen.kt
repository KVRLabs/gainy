package com.kvrae.gainy.presentation.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.text.input.KeyboardType
import com.kvrae.gainy.domain.model.Exercise
import com.kvrae.gainy.domain.model.RoutineExercise
import com.kvrae.gainy.domain.usecase.toKg
import com.kvrae.gainy.domain.usecase.supersetLabels
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.SupersetLabel
import com.kvrae.gainy.presentation.common.formatDuration
import com.kvrae.gainy.presentation.common.formatWeightValue
import com.kvrae.gainy.presentation.settings.REST_PRESETS
import com.kvrae.gainy.presentation.exercises.ExerciseList
import com.kvrae.gainy.presentation.exercises.ExercisesViewModel
import com.kvrae.gainy.presentation.exercises.summary

@Composable
fun RoutineEditorScreen(
    viewModel: RoutineEditorViewModel,
    pickerViewModel: ExercisesViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) { if (state.isSaved) onDone() }

    if (showPicker) {
        ExercisePickerDialog(
            pickerViewModel = pickerViewModel,
            selectedIds = state.exercises.map { it.exercise.id }.toSet(),
            onToggle = viewModel::toggleExercise,
            onDismiss = { showPicker = false },
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text(
                if (state.isNew) "New routine" else "Edit routine",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = viewModel::save, enabled = !state.isLoading) { Text("Save") }
        }
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text("Routine name") },
                    isError = state.showNameError,
                    supportingText = if (state.showNameError) {
                        { Text("Give the routine a name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text(
                    "Exercises (${state.exercises.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            val labels = supersetLabels(state.exercises.map { it.supersetGroup })
            itemsIndexed(state.exercises, key = { _, entry -> entry.id }) { index, entry ->
                RoutineExerciseRow(
                    entry = entry,
                    supersetLabel = labels[index],
                    canSupersetWithNext = index < state.exercises.lastIndex,
                    onSupersetWithNext = { viewModel.supersetWithNext(index) },
                    onRemoveFromSuperset = { viewModel.removeFromSuperset(index) },
                    onChange = { transform -> viewModel.updateExercise(index, transform) },
                    canMoveUp = index > 0,
                    canMoveDown = index < state.exercises.lastIndex,
                    onMoveUp = { viewModel.move(index, index - 1) },
                    onMoveDown = { viewModel.move(index, index + 1) },
                    onRemove = { viewModel.removeAt(index) },
                )
            }
            item {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add exercises")
                }
            }
        }
    }
}

@Composable
private fun RoutineExerciseRow(
    entry: RoutineExercise,
    supersetLabel: String?,
    canSupersetWithNext: Boolean,
    onSupersetWithNext: () -> Unit,
    onRemoveFromSuperset: () -> Unit,
    onChange: ((RoutineExercise) -> RoutineExercise) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val unit = LocalWeightUnit.current
    var sets by remember(entry.id) { mutableStateOf(entry.targetSets.toString()) }
    var reps by remember(entry.id) { mutableStateOf(entry.targetReps?.toString().orEmpty()) }
    var weight by remember(entry.id, unit) {
        mutableStateOf(entry.targetWeight?.let { formatWeightValue(it, unit) }.orEmpty())
    }
    var restMenuOpen by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(top = 12.dp)) {
                    if (supersetLabel != null) SupersetLabel(supersetLabel)
                    Text(entry.exercise.name, fontWeight = FontWeight.SemiBold)
                    Text(entry.exercise.summary(), style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down")
                }
                IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = "Remove") }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                OutlinedTextField(
                    value = sets,
                    onValueChange = { value ->
                        sets = value.filter(Char::isDigit).take(2)
                        sets.toIntOrNull()?.let { n -> onChange { it.copy(targetSets = n.coerceIn(1, 20)) } }
                    },
                    label = { Text("Sets") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = reps,
                    onValueChange = { value ->
                        reps = value.filter(Char::isDigit).take(3)
                        onChange { it.copy(targetReps = reps.toIntOrNull()) }
                    },
                    label = { Text("Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { value ->
                        weight = value.replace(',', '.')
                        onChange { it.copy(targetWeight = weight.toDoubleOrNull()?.let { w -> toKg(unit, w) }) }
                    },
                    label = { Text(unit.label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(onClick = { restMenuOpen = true }) {
                        Icon(Icons.Default.Timer, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Rest ${formatDuration(entry.restSeconds)}")
                    }
                    DropdownMenu(expanded = restMenuOpen, onDismissRequest = { restMenuOpen = false }) {
                        REST_PRESETS.forEach { seconds ->
                            DropdownMenuItem(
                                text = { Text(formatDuration(seconds)) },
                                onClick = {
                                    onChange { it.copy(restSeconds = seconds) }
                                    restMenuOpen = false
                                },
                            )
                        }
                    }
                }
                if (supersetLabel != null) {
                    TextButton(onClick = onRemoveFromSuperset) { Text("Remove from superset") }
                } else if (canSupersetWithNext) {
                    TextButton(onClick = onSupersetWithNext) { Text("Superset with next") }
                }
            }
        }
    }
}

/** Full-screen exercise picker; tapping an exercise toggles it. */
@Composable
fun ExercisePickerDialog(
    pickerViewModel: ExercisesViewModel,
    selectedIds: Set<String>,
    onToggle: (Exercise) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Add exercises",
) {
    val state by pickerViewModel.uiState.collectAsStateWithLifecycle()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    Text(
                        "$title (${selectedIds.size} selected)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
                ExerciseList(
                    state = state,
                    onQueryChange = pickerViewModel::onQueryChange,
                    onMuscleSelected = pickerViewModel::onMuscleSelected,
                    onExerciseClick = onToggle,
                    selectedIds = selectedIds,
                )
            }
        }
    }
}
