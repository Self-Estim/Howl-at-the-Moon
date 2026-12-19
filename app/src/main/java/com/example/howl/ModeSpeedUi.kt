package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

@Composable fun ModeSpeedControl(mode: String) {
    val rate by ModeRates.preference(mode).collectAsStateWithLifecycle()
    val player by Player.playerState.collectAsStateWithLifecycle()
    val enabled = !(mode == "file" && player.activePulseSource?.latencyCompensation == true)
    val name = when (mode) { "file" -> "Player"; "activity" -> "Activity"; else -> "Generator overall" }
    Column {
        Text(name, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ModeRates.set(mode, rate - .25f) }, enabled = enabled && rate > .25f,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease $name speed" }) { Text("−") }
            Text(String.format(Locale.US, "%.2f×", rate), modifier = Modifier.semantics { contentDescription = "$name speed" })
            IconButton(onClick = { ModeRates.set(mode, rate + .25f) }, enabled = enabled && rate < 4f,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase $name speed" }) { Text("+") }
            IconButton(onClick = { ModeRates.set(mode, 1f) }, enabled = enabled,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Reset $name speed to 1×" }) {
                Icon(androidx.compose.ui.res.painterResource(R.drawable.replay), null, Modifier.size(24.dp))
            }
        }
        if (!enabled) Text("Speed follows external synchronization", style = MaterialTheme.typography.bodySmall)
    }
}
