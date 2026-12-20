package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.domain.usecase.barOptions
import com.kvrae.gainy.domain.usecase.calculatePlates
import com.kvrae.gainy.domain.usecase.defaultPlates
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.formatNumber
import com.kvrae.gainy.presentation.common.formatWeightValue

/** Shows which plates to load per side. [initialKg] pre-fills the target. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorDialog(initialKg: Double, onDismiss: () -> Unit) {
    val unit = LocalWeightUnit.current
    var target by remember { mutableStateOf(formatWeightValue(initialKg, unit)) }
    var bar by remember { mutableStateOf(barOptions(unit).first()) }
    val breakdown = target.toDoubleOrNull()?.let { calculatePlates(it, bar, defaultPlates(unit)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Plate calculator") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.replace(',', '.') },
                    label = { Text("Target (${unit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Bar", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    barOptions(unit).forEach { option ->
                        FilterChip(
                            selected = bar == option,
                            onClick = { bar = option },
                            label = { Text("${formatNumber(option)} ${unit.label}") },
                        )
                    }
                }
                Text("Each side", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                when {
                    breakdown == null -> Text("Enter a target weight.")
                    breakdown.perSide.isEmpty() && breakdown.remainder == 0.0 -> Text("Just the bar.")
                    else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        breakdown.perSide.forEach { plate ->
                            AssistChip(onClick = {}, label = { Text(formatNumber(plate)) })
                        }
                    }
                }
                if (breakdown != null && breakdown.remainder > 0) {
                    Text(
                        "${formatNumber(breakdown.remainder)} ${unit.label} can't be loaded with standard plates.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
