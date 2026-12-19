package com.example.howl

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.util.Locale

/** No autofocus: the warning remains at the top until the user chooses a field. */
@Composable fun WakeTimeFields(hour: Int, minute: Int, is24Hour: Boolean,
    setHour: (Int) -> Unit, setMinute: (Int) -> Unit, valid: (Boolean) -> Unit) {
    fun displayHour(value: Int) = if (is24Hour) value else (value % 12).let { if (it == 0) 12 else it }
    fun digits(value: Int) = String.format(Locale.US, "%02d", value)
    var hourText by remember { mutableStateOf(digits(displayHour(hour))) }
    var minuteText by remember { mutableStateOf(digits(minute)) }
    val hourValue = hourText.toIntOrNull()
    val minuteValue = minuteText.toIntOrNull()
    val hourValid = hourValue != null && hourValue in (if (is24Hour) 0..23 else 1..12)
    val minuteValid = minuteValue != null && minuteValue in 0..59
    LaunchedEffect(hourValid, minuteValid) { valid(hourValid && minuteValid) }
    val focus = LocalFocusManager.current
    fun adjustHour(delta: Int) { focus.clearFocus(); val next = (hour + delta + 24) % 24; setHour(next); hourText = digits(displayHour(next)) }
    fun adjustMinute(delta: Int) { focus.clearFocus(); val next = (minute + delta + 60) % 60; setMinute(next); minuteText = digits(next) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = { adjustHour(1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase Wake hour" }) { Text("↑") }
            OutlinedTextField(hourText, onValueChange = { text ->
                if (text.length <= 2 && text.all { it in '0'..'9' }) {
                    hourText = text
                    text.toIntOrNull()?.takeIf { it in (if (is24Hour) 0..23 else 1..12) }?.let {
                        setHour(if (is24Hour) it else it % 12 + if (hour >= 12) 12 else 0)
                    }
                }
            }, label = { Text("Hour") }, singleLine = true, isError = !hourValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Wake hour" })
            IconButton(onClick = { adjustHour(-1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease Wake hour" }) { Text("↓") }
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = { adjustMinute(1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase Wake minute" }) { Text("↑") }
            OutlinedTextField(minuteText, onValueChange = { text ->
                if (text.length <= 2 && text.all { it in '0'..'9' }) {
                    minuteText = text; text.toIntOrNull()?.takeIf { it in 0..59 }?.let(setMinute)
                }
            }, label = { Text("Minute") }, singleLine = true, isError = !minuteValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Wake minute" })
            IconButton(onClick = { adjustMinute(-1) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease Wake minute" }) { Text("↓") }
        }
    }
    if (!is24Hour) TextButton(onClick = { focus.clearFocus(); setHour((hour + 12) % 24) }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(if (hour >= 12) "PM" else "AM")
    }
}
