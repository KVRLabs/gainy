package com.kvrae.gainy.presentation.common

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.WorkoutTemplate
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RoutineCard(
    template: WorkoutTemplate,
    onStartWorkout: (WorkoutTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onEditTemplate: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(template.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (template.description.isNotBlank()) {
                        Text(template.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${template.exercises.size} exercises", style = MaterialTheme.typography.bodySmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Button(onClick = { onStartWorkout(template) }) { Text("Start") }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onDeleteTemplate(template.id) }) { Text("Delete") }
                OutlinedButton(onClick = onEditTemplate) { Text("Edit") }
            }
        }
    }
}

fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d".format(minutes, remainingSeconds)
}

fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))
}
