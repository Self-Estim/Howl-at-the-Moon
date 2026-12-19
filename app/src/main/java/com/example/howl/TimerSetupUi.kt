package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable fun TimerSetupDialog(initialWake: Boolean, close: () -> Unit) {
    var wake by remember { mutableStateOf(initialWake) }
    val revision by TimerAcknowledgment.changes.collectAsStateWithLifecycle()
    val accepted = remember(revision) { TimerAcknowledgment.accepted() }
    val header: @Composable () -> Unit = {
        if (!accepted) TimerRiskAcknowledgment()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(modifier = Modifier.heightIn(min = 48.dp), selected = !wake, onClick = { wake = false }, label = { Text("Sleep") })
            FilterChip(modifier = Modifier.heightIn(min = 48.dp), selected = wake, onClick = { wake = true }, label = { Text("Wake") })
        }
    }
    val footer: @Composable () -> Unit = { if (accepted) TimerRiskAcknowledgment() }
    if (wake) WakeTimerDialog(close, header, footer) else SleepTimerDialog(close, header, footer)
}

@Composable private fun TimerRiskAcknowledgment() {
    val revision by TimerAcknowledgment.changes.collectAsStateWithLifecycle()
    val accepted = remember(revision) { TimerAcknowledgment.accepted() }
    Text(TimerAcknowledgment.WARNING)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = accepted, onCheckedChange = { TimerAcknowledgment.set(it) },
            modifier = Modifier.semantics { contentDescription = "Accept Sleep/Wake risks" })
        Text(TimerAcknowledgment.CHECKBOX)
    }
}

@Composable fun TimerDialogTitle(close: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Sleep / Wake", Modifier.weight(1f))
        PhonePrivacyButton()
        IconButton(onClick = close, modifier = Modifier.size(48.dp).semantics {
            contentDescription = "Close Sleep/Wake"
        }) { Text("\u00d7", style = MaterialTheme.typography.headlineSmall) }
    }
}
