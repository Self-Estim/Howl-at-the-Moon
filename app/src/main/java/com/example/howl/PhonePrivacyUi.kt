package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable fun phoneNamesVisible(): Boolean {
    val mode by Prefs.phonePrivacyMode.collectAsStateWithLifecycle()
    val revision by PhonePrivacy.changes.collectAsStateWithLifecycle()
    return remember(mode, revision) { PhonePrivacy.namesVisible() }
}

@Composable fun PhonePrivacyControl() {
    val mode by Prefs.phonePrivacyMode.collectAsStateWithLifecycle()
    val visible = phoneNamesVisible()
    var show by remember { mutableStateOf(false) }
    Text("Phone display privacy", style = MaterialTheme.typography.titleSmall)
    Button(onClick = { show = true }) { Text(if (mode == PhonePrivacyMode.ALWAYS) "Always show" else if (visible) "Shown temporarily" else "Discreet") }
    Text("Hides file and activity names on this phone. Temporary reveal ends when the app leaves the foreground. System document pickers and logs have their own display.", style = MaterialTheme.typography.bodySmall)
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Phone display privacy") }, text = {
        Column {
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.DISCREET); show = false }) { Text("Discreet") }
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.DISCREET); PhonePrivacy.reveal(); show = false }) { Text("Show temporarily") }
            TextButton(onClick = { PhonePrivacy.set(PhonePrivacyMode.ALWAYS); show = false }) { Text("Always show") }
        }
    }, confirmButton = { TextButton(onClick = { show = false }) { Text("Done") } })
}
