package dev.control.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.wear.compose.material3.*

class ControlActivity : ComponentActivity() {
    private lateinit var model: ControlViewModel
    private var firstFrameReady = false
    private val screenHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val releaseScreen = Runnable { window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    private fun extendScreen() {
        screenHandler.removeCallbacks(releaseScreen)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenHandler.postDelayed(releaseScreen, 60_000L)
    }
    override fun onResume() { super.onResume(); extendScreen() }
    override fun onUserInteraction() { super.onUserInteraction(); extendScreen() }
    override fun dispatchGenericMotionEvent(event: android.view.MotionEvent): Boolean {
        if (event.action == android.view.MotionEvent.ACTION_SCROLL) extendScreen()
        return super.dispatchGenericMotionEvent(event)
    }
    override fun onPause() { screenHandler.removeCallbacks(releaseScreen); releaseScreen.run(); super.onPause() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = ViewModelProvider(this)[ControlViewModel::class.java]
        setContent {
            val state by model.ui.collectAsStateWithLifecycle()
            MaterialTheme { Box(Modifier.fillMaxSize()) { ControllerPages(state, model::adjust, model::linked, model::mute,
                model::playback, { model.stopPlayback() }, model::page, model::catalog, model::action,
                model::option, { finish() }, model::progressMode, model::seekPosition, model::wake, model::modeSpeed, model::navigationChanged, model::footerPlayback, retryConnection = model::retryConnection)
                state.resumeNotice?.let { Text(it, color = Color.White, fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = .85f)).padding(8.dp)) }
            } }
            LaunchedEffect(Unit) {
                // Let the initial control layout draw before connecting services or loading preferences.
                withFrameNanos { }
                withFrameNanos { }
                firstFrameReady = true
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) model.start()
            }
        }
    }
    override fun onStart() { super.onStart(); if (firstFrameReady) model.start() }
    override fun onStop() { model.stop(); super.onStop() }
}

@Composable
fun ControlScreen(state: WatchUiState, adjust: (Int, Int) -> Unit, link: () -> Unit,
                  mute: () -> Unit, playback: () -> Unit, embedded: Boolean = false, autoIncrease: () -> Unit = {},
                  scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
                  deviceConnection: (String, Boolean) -> Unit = { _, _ -> },
                  sleep: (Int) -> Unit = {}, wakeToggle: () -> Unit = {},
                  autoInterval: (Int, Int) -> Unit = { _, _ -> }, autoLink: () -> Unit = {}) {
    val status = state.status
    val canAdjust = state.controlsReady && state.fresh && !state.pending
    CompositionLocalProvider(LocalControlAppearance provides state.presentationConnected) {
    // Keep the widest controls near the equator; top/bottom text stays within the round inset.
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("controller"), contentAlignment = if (embedded) Alignment.TopCenter else Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(184.dp)
            .then(if (embedded) Modifier.verticalScroll(scrollState) else Modifier)) {
            if (!embedded) {
            Text(status?.appName ?: "Control", fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1,
                modifier = Modifier.widthIn(max = 96.dp),
                overflow = TextOverflow.Ellipsis)
            Text(state.message, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
                modifier = Modifier.widthIn(max = 112.dp), overflow = TextOverflow.Ellipsis,
                color = if (state.fresh) Color(0xFF7DE4D4) else Color(0xFFFFC476))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    PowerRow("A", status?.a?.power, status?.a?.limit, canAdjust,
                        { adjust(0, -1) }, { adjust(0, 1) })
                    PowerRow("B", status?.b?.power, status?.b?.limit, canAdjust,
                        { adjust(1, -1) }, { adjust(1, 1) })
                }
                IconButton(onClick = link, enabled = if (status?.powerLinked != null) canAdjust else status != null,
                    modifier = Modifier.size(48.dp).semantics {
                        contentDescription = if (state.linked) "Unlink channels" else "Link channels"
                    }) {
                    ChannelChain(state.linked)
                }
            }
            if (embedded) PowerQuickControls(state, autoIncrease, sleep, wakeToggle)
            if (embedded && dev.control.contract.Features.AUTO_INTERVAL in status?.capabilities.orEmpty()) {
                AutoIntervalControls(state, autoInterval, autoLink)
            }
            if (embedded) DeviceConnections(state, deviceConnection)
            if (!embedded) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = mute, contentPadding = PaddingValues(4.dp), enabled = state.reachable &&
                    (!state.fresh || status?.muted != true || !state.pending),
                    colors = quietButtonColors(),
                    modifier = Modifier.width(74.dp).height(48.dp)) {
                    PillText(if (state.fresh && status?.muted == true) "Unmute" else "Mute")
                }
                Button(onClick = playback, contentPadding = PaddingValues(4.dp),
                    enabled = state.reachable && (!state.fresh || status?.playing == true ||
                        (status?.ready == true && !state.pending)),
                    colors = quietButtonColors(colors = ButtonDefaults.buttonColors(
                        containerColor = if (status?.playing != false)
                            Color(0xFF7E2633) else Color(0xFF17574F),
                        contentColor = Color.White)),
                    modifier = Modifier.width(74.dp).height(48.dp)) {
                    PillText(if (state.fresh && status?.playing == false) "Play" else "Stop")
                }
            }
            if (!embedded) Text(when {
                status?.autoIncrease == true -> "Auto increase on"
                status?.activityName != null -> status.activityName.orEmpty()
                state.pending -> "Awaiting phone"
                else -> "Phone settings"
            }, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
                modifier = Modifier.widthIn(max = 104.dp), overflow = TextOverflow.Ellipsis)
        }
    }
    }
}

@Composable
private fun PowerRow(label: String, power: Int?, limit: Int?, enabled: Boolean,
                     minus: () -> Unit, plus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(40.dp).offset(x = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 11.sp, lineHeight = 12.sp)
            Text(power?.toString() ?: "—", fontSize = if (LocalDensity.current.fontScale > 1.15f) 14.sp else 16.sp,
                lineHeight = 18.sp, maxLines = 1,
                modifier = Modifier.semantics { contentDescription = "Channel $label: ${power ?: "unknown"}, limit ${limit ?: "unknown"}" })
            if (LocalDensity.current.fontScale <= 1.15f) {
                Text(limit?.let { "/$it" } ?: "", fontSize = 9.sp, lineHeight = 10.sp)
            }
        }
        IconButton(onClick = minus, enabled = enabled, colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics {
            contentDescription = "Decrease $label"
        }) { Text("−", fontSize = 24.sp) }
        IconButton(onClick = plus, enabled = enabled, colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics {
            contentDescription = "Increase $label"
        }) { Text("+", fontSize = 24.sp) }
    }
}
