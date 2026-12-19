package com.example.howl

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

fun wakeClock(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("HH:mm"))

@Composable fun WakeTimerButton(modifier: Modifier = Modifier) {
    var show by remember { mutableStateOf(false) }
    val revision by WakeTimer.changes.collectAsStateWithLifecycle()
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        WakeTimer.refresh()
        onPauseOrDispose { }
    }
    val plan = remember(revision) { WakeTimer.plan() }
    Button(onClick = { show = true }, modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 50.dp),
        contentPadding = PaddingValues(2.dp), colors = ButtonDefaults.buttonColors(
            containerColor = if (plan != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            contentColor = if (plan != null) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary),
        ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics {
            contentDescription = "Wake timer"
            stateDescription = plan?.let { "Armed for ${wakeClock(it.atMillis)}" } ?: "Off"
        }) {
            Icon(painterResource(R.drawable.wake_sun), null, Modifier.size(if (plan == null) 24.dp else 18.dp))
            plan?.let { Text(wakeClock(it.atMillis), fontSize = 10.sp) }
        }
    }
    if (show) TimerSetupDialog(true) { show = false }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun WakeTimerDialog(close: () -> Unit, header: @Composable () -> Unit = {}, footer: @Composable () -> Unit = {}) {
    val acknowledgmentRevision by TimerAcknowledgment.changes.collectAsStateWithLifecycle()
    val accepted = remember(acknowledgmentRevision) { TimerAcknowledgment.accepted() }
    val context = LocalContext.current
    val revision by WakeTimer.changes.collectAsStateWithLifecycle()
    val plan = remember(revision) { WakeTimer.plan() }
    val saved = remember(revision) { WakeTimer.settings() }
    val selectedPowers by MainOptions.state.collectAsStateWithLifecycle()
    val namesVisible = phoneNamesVisible()
    val selectedActivity by ActivityHost.currentActivity.collectAsStateWithLifecycle()
    val initial = plan?.let { Instant.ofEpochMilli(it.atMillis).atZone(ZoneId.systemDefault()).toLocalTime() }
        ?: LocalTime.of(saved.hour, saved.minute)
    val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context))
    var validTime by remember { mutableStateOf(true) }
    var mode by remember { mutableStateOf(plan?.selection?.mode ?: saved.mode) }
    var useCurrentPower by remember { mutableStateOf(saved.useCurrentPowers) }
    var a by remember { mutableIntStateOf(saved.powerA) }
    var b by remember { mutableIntStateOf(saved.powerB) }
    var error by remember { mutableStateOf("") }
    var chosenActivity by remember { mutableStateOf(WakeTimer.selectedActivity()) }
    var showActivityPicker by remember { mutableStateOf(false) }
    var chosenFile by remember { mutableStateOf(WakeTimer.selectedFile()) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { WakeTimer.selectFile(uri); chosenFile = uri.toString() }
            .onFailure { error = "File access unavailable. Choose a local file." }
    }
    AlertDialog(onDismissRequest = close, modifier = Modifier.imePadding(),
        properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false),
        title = { TimerDialogTitle(close) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            header()
            Text(WakeTimer.RESTART_NOTICE)
            plan?.let { Text("Armed ${wakeClock(it.atMillis)} · ${if (namesVisible) it.selection.label else "Selected source"} · A ${it.powerA} / B ${it.powerB}") }
            Text("Selection for next arming")
            WakeTimeFields(time.hour, time.minute, time.is24hour,
                { time.hour = it }, { time.minute = it }, { validTime = it })
            Text("One-time start: ${Instant.ofEpochMilli(WakeTimer.nextTime(time.hour, time.minute)).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"))}")
            Text("Playback mode")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("file" to "Player", "activity" to "Activity", "generator" to "Generator").forEach { (value, title) ->
                    FilterChip(selected = mode == value, onClick = { mode = value }, label = { Text(title) })
                }
            }
            if (mode == "file") {
                Text(if (!namesVisible) "Selected Wake file" else chosenFile?.let { runCatching { Uri.parse(it).getName(context) }.getOrDefault("Selected file") }
                    ?: "Uses the last Player file unless you choose another")
                TextButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choose Wake file") }
                Text("Starts at the beginning. This does not change current playback.")
            } else if (mode == "activity") {
                Text("Activity: ${PhonePrivacy.activityLabel(chosenActivity ?: selectedActivity.type, namesVisible)}")
                TextButton(onClick = { showActivityPicker = true }) { Text("Choose Wake activity") }
                Text("This choice does not change current playback.")
            } else Text("Current Generator settings")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(useCurrentPower, onCheckedChange = { useCurrentPower = it })
                Text("Use current selected powers")
            }
            if (!useCurrentPower) {
                SliderWithLabel("Wake power A", a.toFloat(), { a = it.toInt() }, {},
                    0f..Prefs.powerLimitA.value.coerceAtLeast(1).toFloat(), steps = (Prefs.powerLimitA.value - 1).coerceAtLeast(0), valueDisplay = { it.toInt().toString() })
                SliderWithLabel("Wake power B", b.toFloat(), { b = it.toInt() }, {},
                    0f..Prefs.powerLimitB.value.coerceAtLeast(1).toFloat(), steps = (Prefs.powerLimitB.value - 1).coerceAtLeast(0), valueDisplay = { it.toInt().toString() })
            }
            Text("Targets: A ${if (useCurrentPower) selectedPowers.channelAPower else a} · B ${if (useCurrentPower) selectedPowers.channelBPower else b}")
            Text("Saves this selection when armed. Output rises gently over 10 seconds. Skips if playing, muted or unavailable; never retries a missed start.")
            if (!WakeTimer.canSchedule()) TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }) { Text("Allow Alarms & reminders") }
            if (WakeTimer.lastResult.isNotEmpty()) Text(WakeTimer.lastResult)
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            footer()
        }
    }, confirmButton = { TextButton(enabled = accepted && validTime, onClick = {
        runCatching {
            val powers = MainOptions.state.value
            WakeTimer.arm(time.hour, time.minute, mode, if (useCurrentPower) powers.channelAPower else a,
                if (useCurrentPower) powers.channelBPower else b, useCurrentPower)
            if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            close()
        }.onFailure { error = it.message ?: "Could not arm Wake" }
    }) { Text(if (plan == null) "Arm Wake" else "Replace Wake") } }, dismissButton = {
        TextButton(onClick = { WakeTimer.cancel(); close() }) { Text("Cancel Wake") }
    })
    if (showActivityPicker) AlertDialog(onDismissRequest = { showActivityPicker = false },
        title = { Text("Choose Wake activity") }, text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                ActivityType.entries.filterNot { it.isCalibration }.forEach { type ->
                    FilterChip(selected = type == (chosenActivity ?: selectedActivity.type), onClick = {
                        WakeTimer.selectActivity(type)
                        chosenActivity = type
                        showActivityPicker = false
                    }, label = { Text(PhonePrivacy.activityLabel(type, namesVisible)) })
                }
            }
        }, confirmButton = { TextButton(onClick = { showActivityPicker = false }) { Text("Close") } })
}
