package dev.control.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*

@Composable fun WatchStartingFrame(message: String, retry: () -> Unit = {}) {
    val title = when (message) {
        "Connecting" -> "Connecting to phone…"
        "Awaiting phone", "Updating" -> "Waiting for phone…"
        "Enable watch control on phone" -> "Watch control is off"
        "Wear services unavailable" -> "Watch connection unavailable"
        else -> message.ifBlank { "Connecting to phone…" }
    }
    val help = when (message) {
        "Enable watch control on phone" -> "In Moon: Settings → Remote access → Allow paired watch control."
        "Wear services unavailable" -> "Check your watch’s connection to the paired phone, then retry."
        else -> "Open Howl at the Moon on your paired phone. Check paired watch control there."
    }
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("watch-starting"), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 170.dp).padding(horizontal = 8.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.watch_starting), "Starting Control", Modifier.size(32.dp), tint = Color(0xFFBBBBBB))
            Text(title, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text(help, color = Color(0xFFDDDDDD), fontSize = 10.sp, textAlign = TextAlign.Center)
            TextButton(onClick = retry, modifier = Modifier.heightIn(min = 48.dp)) { Text("Retry") }
        }
    }
}
