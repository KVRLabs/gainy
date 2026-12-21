package com.kvrae.gainy.presentation.body

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.domain.model.MeasurementType
import com.kvrae.gainy.presentation.charts.ChartCard
import com.kvrae.gainy.presentation.charts.ChartPoint
import com.kvrae.gainy.presentation.charts.LineChart
import com.kvrae.gainy.presentation.common.LocalWeightUnit
import com.kvrae.gainy.presentation.common.formatDate

@Composable
fun BodyScreen(viewModel: BodyViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val unit = LocalWeightUnit.current
    val type = state.selected
    var input by remember(type, unit) { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Body measurements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            MeasurementType.entries.forEach { option ->
                FilterChip(
                    selected = option == type,
                    onClick = { viewModel.select(option) },
                    label = { Text(option.label + if (option in state.loggedTypes) " •" else "") },
                )
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("${type.label} (${type.unitLabel(unit)})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                input.toDoubleOrNull()?.let { viewModel.log(type.toStored(it, unit)) }
                                input = ""
                            },
                            enabled = (input.toDoubleOrNull() ?: 0.0) > 0,
                        ) { Text("Log") }
                    }
                }
            }
            item {
                val points = state.entries.map {
                    ChartPoint(
                        x = it.date.toDouble(),
                        y = type.display(it.value, unit),
                        xLabel = formatDate(it.date),
                        yLabel = type.format(it.value, unit),
                    )
                }
                ChartCard(
                    title = "${type.label} (${type.unitLabel(unit)})",
                    subtitle = "${points.size} entries",
                    tableRows = if (points.size < 2) emptyList() else points.reversed().map { it.xLabel to it.yLabel },
                ) {
                    LineChart(points)
                }
            }
            items(state.entries.reversed(), key = { it.id }) { entry ->
                ListItem(
                    headlineContent = { Text(type.format(entry.value, unit)) },
                    supportingContent = { Text(formatDate(entry.date)) },
                    trailingContent = {
                        IconButton(onClick = { viewModel.delete(entry.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete entry")
                        }
                    },
                )
                HorizontalDivider()
            }
        }
    }
}
