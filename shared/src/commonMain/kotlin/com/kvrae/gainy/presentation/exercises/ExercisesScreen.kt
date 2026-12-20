package com.kvrae.gainy.presentation.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.domain.model.Exercise

@Composable
fun ExercisesScreen(
    viewModel: ExercisesViewModel,
    onExerciseClick: (Exercise) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseList(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onMuscleSelected = viewModel::onMuscleSelected,
        onExerciseClick = onExerciseClick,
    )
}

/**
 * Searchable, filterable exercise list. Also used as a picker: pass [selectedIds]
 * to show a check mark next to chosen exercises.
 */
@Composable
fun ExerciseList(
    state: ExercisesUiState,
    onQueryChange: (String) -> Unit,
    onMuscleSelected: (String?) -> Unit,
    onExerciseClick: (Exercise) -> Unit,
    modifier: Modifier = Modifier,
    selectedIds: Set<String> = emptySet(),
) {
    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search ${state.exercises.size} exercises") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            item {
                FilterChip(
                    selected = state.muscle == null,
                    onClick = { onMuscleSelected(null) },
                    label = { Text("All") },
                )
            }
            items(state.muscles) { muscle ->
                FilterChip(
                    selected = state.muscle == muscle,
                    onClick = { onMuscleSelected(if (state.muscle == muscle) null else muscle) },
                    label = { Text(muscle.titleCase()) },
                )
            }
        }
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        if (state.exercises.isEmpty()) {
            Text(
                "No exercises match your search.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(state.exercises, key = { it.id }) { exercise ->
                ListItem(
                    headlineContent = { Text(exercise.name) },
                    supportingContent = { Text(exercise.summary()) },
                    trailingContent = if (exercise.id in selectedIds) {
                        { Icon(Icons.Default.Check, contentDescription = "Selected") }
                    } else null,
                    modifier = Modifier.clickable { onExerciseClick(exercise) },
                )
                HorizontalDivider()
            }
        }
    }
}

fun Exercise.summary(): String = listOfNotNull(
    primaryMuscles.joinToString { it.titleCase() }.ifEmpty { null },
    equipment?.titleCase(),
    if (isCustom) "Custom" else null,
).joinToString(" • ")

fun String.titleCase(): String =
    split(' ').joinToString(" ") { word -> word.replaceFirstChar { it.uppercaseChar() } }
