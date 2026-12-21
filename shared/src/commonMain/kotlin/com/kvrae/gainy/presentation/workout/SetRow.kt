package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.model.SetType
import com.kvrae.gainy.domain.model.WorkoutSet
import com.kvrae.gainy.domain.usecase.kgTo
import com.kvrae.gainy.domain.usecase.toKg
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.formatNumber
import com.kvrae.gainy.presentation.common.formatWeightValue

/** Callbacks for one set row. Weight values are in kilograms. */
class SetActions(
    val onValuesChange: (setId: String, reps: Int, weightKg: Double) -> Unit,
    val onTypeChange: (setId: String, SetType) -> Unit,
    val onRpeChange: (setId: String, Double?) -> Unit,
    val onToggleCompleted: (WorkoutSet) -> Unit,
    val onDelete: (setId: String) -> Unit,
)

@Composable
fun SetTableHeader(showCheck: Boolean = true) {
    val unit = LocalWeightUnit.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        HeaderCell("Set", Modifier.width(40.dp))
        HeaderCell("Previous", Modifier.weight(1.3f))
        HeaderCell(unit.label, Modifier.weight(1f))
        HeaderCell("Reps", Modifier.weight(1f))
        if (showCheck) HeaderCell("", Modifier.width(48.dp))
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/**
 * One editable set: type/number badge, last session's value, weight and reps fields and a check button.
 * Swipe left to delete.
 */
@Composable
fun SetRow(
    set: WorkoutSet,
    label: String,
    previous: WorkoutSet?,
    actions: SetActions,
    showCheck: Boolean = true,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) actions.onDelete(set.id) },
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete set", tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
        SetRowContent(set, label, previous, actions, showCheck)
    }
}

@Composable
private fun SetRowContent(
    set: WorkoutSet,
    label: String,
    previous: WorkoutSet?,
    actions: SetActions,
    showCheck: Boolean,
) {
    val unit = LocalWeightUnit.current
    var weight by remember(set.id, unit) { mutableStateOf(formatWeightValue(set.weight, unit)) }
    var reps by remember(set.id) { mutableStateOf(set.reps.toString()) }
    var menuOpen by remember { mutableStateOf(false) }
    var rpeDialogOpen by remember { mutableStateOf(false) }

    fun push() {
        val repsValue = reps.toIntOrNull() ?: 0
        val weightKg = weight.toDoubleOrNull()?.let { toKg(unit, it) } ?: 0.0
        actions.onValuesChange(set.id, repsValue, weightKg)
    }

    if (rpeDialogOpen) {
        RpeDialog(
            current = set.rpe,
            onSelect = { actions.onRpeChange(set.id, it); rpeDialogOpen = false },
            onDismiss = { rpeDialogOpen = false },
        )
    }

    val background = if (set.isCompleted && showCheck) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(background).padding(vertical = 4.dp),
    ) {
        Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            TextButton(onClick = { menuOpen = true }) {
                Text(
                    label,
                    fontWeight = FontWeight.Bold,
                    color = when (set.type) {
                        SetType.WARMUP -> MaterialTheme.colorScheme.tertiary
                        SetType.DROP, SetType.FAILURE -> MaterialTheme.colorScheme.error
                        SetType.NORMAL -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                SetType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type.displayName()) },
                        onClick = { actions.onTypeChange(set.id, type); menuOpen = false },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(set.rpe?.let { "RPE ${formatNumber(it)}" } ?: "Set RPE…") },
                    onClick = { menuOpen = false; rpeDialogOpen = true },
                )
                DropdownMenuItem(
                    text = { Text("Delete set") },
                    onClick = { menuOpen = false; actions.onDelete(set.id) },
                )
            }
        }
        Text(
            previous?.let { "${formatNumber(kgTo(unit, it.weight))} × ${it.reps}" } ?: "—",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.3f),
        )
        CompactNumberField(
            value = weight,
            onValueChange = { weight = it.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(6); push() },
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
        )
        CompactNumberField(
            value = reps,
            onValueChange = { reps = it.filter(Char::isDigit).take(3); push() },
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f),
        )
        if (showCheck) Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            FilledIconToggleButton(
                checked = set.isCompleted,
                onCheckedChange = { actions.onToggleCompleted(set) },
            ) {
                Icon(Icons.Default.Check, contentDescription = if (set.isCompleted) "Mark not done" else "Complete set")
            }
        }
    }
}

@Composable
private fun CompactNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .padding(horizontal = 4.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RpeDialog(current: Double?, onSelect: (Double?) -> Unit, onDismiss: () -> Unit) {
    val options = (12..20).map { it / 2.0 } // 6.0 .. 10.0 in 0.5 steps
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate of perceived exertion") },
        text = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = current == null, onClick = { onSelect(null) }, label = { Text("None") })
                options.forEach { rpe ->
                    FilterChip(
                        selected = current == rpe,
                        onClick = { onSelect(rpe) },
                        label = { Text(formatNumber(rpe)) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

fun SetType.displayName(): String = when (this) {
    SetType.WARMUP -> "Warm-up"
    SetType.NORMAL -> "Normal"
    SetType.DROP -> "Drop set"
    SetType.FAILURE -> "Failure"
}

/** Badge for a set: W/D/F for special sets, otherwise the working-set number. */
fun setLabels(sets: List<WorkoutSet>): List<String> {
    var working = 0
    return sets.map { set ->
        when (set.type) {
            SetType.WARMUP -> "W"
            SetType.DROP -> "D"
            SetType.FAILURE -> { working++; "F" }
            SetType.NORMAL -> { working++; working.toString() }
        }
    }
}
