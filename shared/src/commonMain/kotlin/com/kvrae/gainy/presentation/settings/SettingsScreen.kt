package com.kvrae.gainy.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.repository.SettingsRepository
import com.kvrae.gainy.presentation.common.formatDuration

val REST_PRESETS = listOf(30, 60, 90, 120, 150, 180, 240, 300)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    repository: SettingsRepository,
    onBack: () -> Unit,
    extraContent: @Composable () -> Unit = {},
) {
    val settings by repository.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingTitle("Weight unit", "Existing workouts are converted for display; nothing is lost when switching.")
            SingleChoiceSegmentedButtonRow {
                WeightUnit.entries.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = settings.weightUnit == unit,
                        onClick = { repository.setWeightUnit(unit) },
                        shape = SegmentedButtonDefaults.itemShape(index, WeightUnit.entries.size),
                        label = { Text(unit.label) },
                    )
                }
            }
            HorizontalDivider()
            SettingTitle("Default rest timer", "Used for exercises that don't set their own rest time.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REST_PRESETS.forEach { seconds ->
                    FilterChip(
                        selected = settings.defaultRestSeconds == seconds,
                        onClick = { repository.setDefaultRestSeconds(seconds) },
                        label = { Text(formatDuration(seconds)) },
                    )
                }
            }
            extraContent()
        }
    }
}

@Composable
fun SettingTitle(title: String, subtitle: String? = null) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}
