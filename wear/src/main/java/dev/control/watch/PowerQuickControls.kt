package dev.control.watch

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*
import dev.control.contract.Features
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable internal fun PowerQuickControls(state: WatchUiState, auto: () -> Unit,
    sleep: (Int) -> Unit, wake: () -> Unit) {
    val status = state.status
    val caps = status?.capabilities.orEmpty()
    val enabled = state.controlsReady && state.fresh && !state.pending
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        if (Features.TRANSPORT in caps) QuickIcon(R.drawable.auto_increase, "Auto increase", status?.autoIncrease == true,
            null, enabled, auto)
        if (Features.TIMER in caps) {
            val seconds = status?.sleep?.remainingSeconds
            val rounded = seconds?.let { (it + 59) / 60 }
            QuickIcon(R.drawable.sleep_fade, "Sleep timer", seconds != null,
                rounded?.let { "${it}m" }, enabled) {
                sleep(if (seconds == null) status?.sleep?.selectedMinutes ?: 30 else 0)
            }
        }
        if (Features.WAKE in caps) {
            val at = status?.wake?.atMillis
            QuickIcon(R.drawable.wake_sun, "Wake timer", at != null,
                at?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")) },
                enabled, wake)
        }
    }
}

@Composable private fun QuickIcon(icon: Int, label: String, active: Boolean, time: String?,
    enabled: Boolean, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, contentPadding = PaddingValues(2.dp),
        colors = quietButtonColors(colors = ButtonDefaults.buttonColors(
            containerColor = if (active) Color(0xFF17574F) else Color(0xFF39334D), contentColor = Color.White)),
        modifier = Modifier.size(48.dp).semantics {
            contentDescription = label
            stateDescription = if (active) "On${time?.let { ", $it" } ?: ""}" else "Off"
        }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), null, Modifier.size(if (time == null) 24.dp else 18.dp).testTag("quick-$label-glyph"))
            time?.let {
                PillText(it, maximum = 12.sp, minimum = 8.sp, lineHeight = 14.sp,
                    align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}
