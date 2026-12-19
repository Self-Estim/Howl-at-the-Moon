package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable fun phoneNamesVisible(): Boolean {
    val revision by PhonePrivacy.changes.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { while (true) { WatchDisplay.status(); kotlinx.coroutines.delay(500) } }
    return remember(revision) { PhonePrivacy.namesVisible() }
}

@Composable fun PhonePrivacyControl() {
    val visible = phoneNamesVisible()
    val mode = WatchDisplay.status().mode
    var show by remember { mutableStateOf(false) }
    Text("Display privacy (phone and watch)", style = MaterialTheme.typography.titleSmall)
    Button(onClick = { show = true }) { Text(if (mode == dev.control.contract.DisplayMode.ALWAYS) "Always show" else if (visible) "Shown temporarily" else "Discreet") }
    Text("One privacy choice for phone and watch. Temporary reveal ends when the screen that revealed names leaves its viewing context. System document pickers and logs have their own display.", style = MaterialTheme.typography.bodySmall)
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Display privacy (phone and watch)") }, text = {
        Column {
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.DISCREET); show = false }) { Text("Discreet") }
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.DISCREET); PhonePrivacy.reveal(); show = false }) { Text("Show temporarily") }
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.ALWAYS); show = false }) { Text("Always show") }
        }
    }, confirmButton = { TextButton(onClick = { show = false }) { Text("Done") } })
}
