package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import dev.control.contract.DisplayMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SleepTimerButton(modifier: Modifier = Modifier) {
    var show by remember { mutableStateOf(false) }
    var buttonStatus by remember { mutableStateOf(SleepTimer.status()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { buttonStatus = SleepTimer.status(); delay(1000) }
        }
    }
    TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text("Sleep timer") } }, state = rememberTooltipState()) {
        Button(onClick = { show = true }, contentPadding = PaddingValues(2.dp), modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 50.dp)
            .semantics { contentDescription = "Sleep timer"
                stateDescription = buttonStatus.remainingSeconds?.let {
                    "${if (buttonStatus.fading) "Fading, " else ""}$it seconds remaining"
                } ?: "Off" }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (buttonStatus.remainingSeconds != null) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary,
                    contentColor = if (buttonStatus.remainingSeconds != null) MaterialTheme.colorScheme.onTertiary
                        else MaterialTheme.colorScheme.onPrimary)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.sleep_fade), contentDescription = null,
                    modifier = Modifier.size(if (buttonStatus.remainingSeconds == null) 24.dp else 18.dp))
                buttonStatus.remainingSeconds?.let { seconds ->
                    Text("${(seconds + 59) / 60}m", fontSize = 10.sp)
                }
            }
        }
    }
    if (show) TimerSetupDialog(false) { show = false }
}

@Composable fun SleepTimerDialog(close: () -> Unit, header: @Composable () -> Unit = {}, footer: @Composable () -> Unit = {}) {
        val revision by TimerAcknowledgment.changes.collectAsStateWithLifecycle()
        val accepted = remember(revision) { TimerAcknowledgment.accepted() }
        var status by remember { mutableStateOf(SleepTimer.status()) }
        var minutes by remember { mutableIntStateOf(status.selectedMinutes) }
        var tappedPreset by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(Unit) { while (true) { status = SleepTimer.status(); delay(1000) } }
        AlertDialog(onDismissRequest = close, title = { Text("Sleep / Wake") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                header()
                Text("Fades output over the final 10 seconds, then stops. Time includes pause and mute; power settings stay unchanged. Changing or cancelling a fading timer stops playback first.")
                status.remainingSeconds?.let { seconds ->
                    Text("${if (status.fading) "Fading; stops in" else "Timer running; stops in"} ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}")
                    LinearProgressIndicator(progress = { (1f - seconds / (status.selectedMinutes * 60f)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
                Row {
                    TextButton(enabled = accepted || status.remainingSeconds != null, onClick = { SleepTimer.set(if (status.remainingSeconds == null) minutes else 0); status = SleepTimer.status() }) {
                        Text(if (status.remainingSeconds == null) "Start timer" else "Stop timer")
                    }
                    if (status.remainingSeconds != null) TextButton(enabled = accepted, onClick = { SleepTimer.set(minutes); status = SleepTimer.status() }) { Text("Restart") }
                }
                Text("Stop in:")
                listOf(15, 30, 60, 90, 120, 180, 240, 300).chunked(2).forEach { presets -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { presets.forEach { value ->
                    FilterChip(modifier = Modifier.heightIn(min = 48.dp), selected = tappedPreset == value, onClick = { minutes = value; tappedPreset = value }, label = { Text("$value min") })
                } } }
                SliderWithLabel(label = "Duration (minutes)", value = minutes.toFloat(),
                    onValueChange = { minutes = it.toInt(); if (tappedPreset != minutes) tappedPreset = null }, onValueChangeFinished = {},
                    valueRange = 1f..300f, steps = 298, valueDisplay = { it.toInt().toString() })
                footer()
            } }, confirmButton = { TextButton(onClick = close) { Text("Done") } })
}

@Composable
fun WatchDisplayButton() {
    var show by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(WatchDisplay.status()) }
    LaunchedEffect(Unit) { while (true) { status = WatchDisplay.status(); delay(500) } }
    val label = when (status.mode) {
        DisplayMode.DISCREET, DisplayMode.TEMPORARY -> "Discreet"
        DisplayMode.ALWAYS -> "Always Show 🔒"
    }
    Text("Watch activity display", style = MaterialTheme.typography.titleSmall)
    Button(onClick = { show = true }) {
        Text(label, color = if (status.mode == DisplayMode.DISCREET) MaterialTheme.colorScheme.onPrimary else Color(0xFFFF8A80),
            textDecoration = if (status.mode == DisplayMode.TEMPORARY) TextDecoration.LineThrough else TextDecoration.None)
    }
    Text("Controls app, activity and file names on the watch. Temporary display ends when you leave the watch page.",
        style = MaterialTheme.typography.bodySmall)
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Watch activity display") },
        text = { Column {
            DisplayMode.entries.forEach { mode ->
                TextButton(enabled = mode != DisplayMode.TEMPORARY || status.temporaryAvailable,
                    onClick = { WatchDisplay.set(mode); status = WatchDisplay.status(); show = false }) {
                    Text(when (mode) {
                        DisplayMode.DISCREET -> "Discreet"
                        DisplayMode.TEMPORARY -> "Discreet — show temporarily"
                        DisplayMode.ALWAYS -> "Always Show 🔒"
                    }, color = if (mode == DisplayMode.DISCREET) MaterialTheme.colorScheme.onSurface else Color(0xFFFF8A80),
                        textDecoration = if (mode == DisplayMode.TEMPORARY) TextDecoration.LineThrough else TextDecoration.None)
                }
            }
            if (!status.temporaryAvailable) Text("Open Control on the connected watch to show names temporarily.")
        } }, confirmButton = { TextButton(onClick = { show = false }) { Text("Done") } })
}

@Composable
fun RecentFilesButton() {
    val namesVisible = phoneNamesVisible()
    var show by remember { mutableStateOf(false) }
    Button(onClick = { show = true }) { Text("Recent files") }
    if (show) {
        val revision by RecentFiles.changes.collectAsStateWithLifecycle()
        val entries = remember(revision) { RecentFiles.entries() }
        var message by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { show = false }, title = { Text("Recent files") },
            text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(message)
                if (entries.isEmpty()) Text("Open a file on the phone to add it here and on the watch.")
                entries.forEach { file ->
                    Text(if (namesVisible) "File ${file.number}: ${file.name}" else "File ${file.number}")
                    Row {
                        TextButton(onClick = { if (RecentFiles.load(file.id)) show = false
                            else message = "Access unavailable. Open this file again using the file picker." }) { Text("Load stopped") }
                        TextButton(onClick = { RecentFiles.forget(file.id) }) { Text("Forget") }
                    }
                }
            } }, confirmButton = { TextButton(onClick = { show = false }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { RecentFiles.clear() }) { Text("Clear history") } })
    }
}
