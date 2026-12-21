package com.kvrae.gainy.presentation.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.gainy.data.timer.RestTimer
import com.kvrae.gainy.domain.model.RestTimerState
import com.kvrae.gainy.presentation.common.formatDuration
import kotlinx.coroutines.delay

/** Countdown bar for the running rest timer; vibrates and hides itself when time is up. */
@Composable
fun RestTimerBar(state: RestTimerState, timer: RestTimer) {
    val haptics = LocalHapticFeedback.current
    var remaining by remember(state) { mutableIntStateOf(timer.remainingSeconds(state)) }

    LaunchedEffect(state) {
        while (true) {
            remaining = timer.remainingSeconds(state)
            if (remaining <= 0) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                timer.dismiss()
                break
            }
            delay(250)
        }
    }

    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Rest • ${state.exerciseName}", style = MaterialTheme.typography.labelMedium)
                    Text(
                        formatDuration(remaining),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(onClick = { timer.adjust(-15) }) { Text("−15s") }
                OutlinedButton(onClick = { timer.adjust(15) }) { Text("+15s") }
                TextButton(onClick = { timer.dismiss() }) { Text("Skip") }
            }
            LinearProgressIndicator(
                progress = { remaining / state.totalSeconds.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}
