package dev.control.watch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.BasicSwipeToDismissBox
import androidx.wear.compose.foundation.GestureInclusion
import androidx.wear.compose.foundation.edgeSwipeToDismiss
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.*
import dev.control.contract.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

typealias PageAction = (Command, String, String, Boolean?, Int, Int, Int) -> Unit
typealias WakeAction = (Boolean, Int, Int, String, Int?, Int?) -> Unit

@Composable fun ControllerPages(state: WatchUiState, adjust: (Int, Int) -> Unit, link: () -> Unit,
    mute: () -> Unit, playback: () -> Unit, stop: () -> Unit, pageChanged: (Int) -> Unit,
    catalog: (String, Int) -> Unit, action: PageAction,
    option: (Command, Int, DisplayMode?) -> Unit = { _, _, _ -> }, exit: () -> Unit = {},
    progressModeChanged: () -> Unit = {}, seekPosition: (String, Int) -> Unit = { _, _ -> },
    wake: WakeAction = { _, _, _, _, _, _ -> },
    modeSpeed: (String, Int) -> Unit = { _, _ -> },
    navigationChanged: (SavedNavigation) -> Unit = {}, footerPlayback: () -> Unit = playback,
    retryConnection: () -> Unit = {}) {
    if (!state.contentReady) {
        val startupDismiss = rememberSwipeToDismissBoxState()
        BasicSwipeToDismissBox(onDismissed = exit, state = startupDismiss) { background ->
            if (!background) WatchStartingFrame(state.message, retryConnection)
        }
        return
    }
    val status = state.status
    val capabilities = status?.capabilities.orEmpty()
    // Stable wire IDs are independent of visible positions and optional pages.
    val pages = remember(capabilities) { buildList {
        add(0)
        if (Features.TRANSPORT in capabilities || Features.SEEK in capabilities || Features.FILES in capabilities) add(3)
        if (Features.GENERATOR in capabilities) add(4)
        if (Features.ACTIVITIES in capabilities) add(1)
        if (Features.TIMER in capabilities || Features.WAKE in capabilities) add(2)
    } }
    val pager = key(state.entry, pages) {
        rememberPagerState(initialPage = pages.size * 1000 + pages.indexOf(state.navigation?.page ?: 0).coerceAtLeast(0),
            pageCount = { pages.size * 2001 })
    }
    val directDrag = rememberPageDragging(pager)
    val edgeWidth = 30.dp
    val edgePixels = with(androidx.compose.ui.platform.LocalDensity.current) { edgeWidth.toPx() }
    val pageIndex = pager.currentPage % pages.size
    val page = pages[pageIndex]
    val initial = state.navigation
    fun position(id: Int) = initial?.scroll?.get(id.toString()) ?: listOf(0, 0)
    val powerScroll = key(state.entry) { rememberScrollState(position(0)[0]) }
    val activityScroll = key(state.entry) { rememberLazyListState(position(1)[0], position(1)[1]) }
    val playerScroll = key(state.entry) { rememberLazyListState(position(3)[0], position(3)[1]) }
    val generatorScroll = key(state.entry) { rememberLazyListState(position(4)[0], position(4)[1]) }
    val timerScroll = key(state.entry) { rememberLazyListState(position(2)[0], position(2)[1]) }
    val dismiss = rememberSwipeToDismissBoxState()
    val edge = remember(edgePixels) { object : GestureInclusion {
        override fun ignoreGestureStart(offset: Offset, layoutCoordinates: LayoutCoordinates) = offset.x < edgePixels
    } }
    val scope = rememberCoroutineScope()
    var seekGestureActive by remember { mutableStateOf(false) }
    var showWakeSettings by rememberSaveable(state.entry) { mutableStateOf(false) }
    LaunchedEffect(state.entry, pages) {
        snapshotFlow {
            SavedNavigation(page = pages[pager.currentPage % pages.size], scroll = mapOf(
                "0" to listOf(powerScroll.value, 0),
                "1" to listOf(activityScroll.firstVisibleItemIndex, activityScroll.firstVisibleItemScrollOffset),
                "2" to listOf(timerScroll.firstVisibleItemIndex, timerScroll.firstVisibleItemScrollOffset),
                "3" to listOf(playerScroll.firstVisibleItemIndex, playerScroll.firstVisibleItemScrollOffset),
                "4" to listOf(generatorScroll.firstVisibleItemIndex, generatorScroll.firstVisibleItemScrollOffset)))
        }.collect { navigationChanged(it) }
    }
    LaunchedEffect(pager.currentPage, pager.isScrollInProgress) { if (!pager.isScrollInProgress) pageChanged(page) }
    val canAct = state.controlsReady && state.fresh && !state.pending && !pager.isScrollInProgress && !directDrag.active
    fun send(command: Command, target: String = "", item: String = "", value: Boolean? = null,
        channel: Int = 0, direction: Int = 0, minutes: Int = 0) = action(command, target, item, value, channel, direction, minutes)
    fun showTimers() { showWakeSettings = true; scope.launch { pager.animateScrollToPage(pages.size * 1000 + pages.indexOf(2).coerceAtLeast(0)) } }
    val visibleNames = status?.display?.mode != DisplayMode.DISCREET && state.namesVisible && (!pager.isScrollInProgress || status?.display?.mode == DisplayMode.ALWAYS)
    val labels = mapOf(0 to "Power", 1 to "Activity", 2 to "Sleep/Wake", 3 to "Player", 4 to "Generator")
    CompositionLocalProvider(LocalControlAppearance provides state.presentationConnected) {
        BasicSwipeToDismissBox(onDismissed = exit, state = dismiss) { background ->
            if (!background) Column(Modifier.fillMaxSize().background(Color.Black).edgeSwipeToDismiss(dismiss, edgeWidth = edgeWidth)
                .padding(top = 14.dp).testTag("pages").semantics {
                    customActions = listOf(CustomAccessibilityAction("Next page") {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }; true
                    }, CustomAccessibilityAction("Previous page") {
                        scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }; true
                    })
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth().headerPaging(edgePixels, directDrag),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                    Box(Modifier.size(4.dp).background(if (state.fresh) Color(0xFF7DE4D4) else Color(0xFFFFC476), androidx.compose.foundation.shape.CircleShape))
                    Text("${labels[page]} ${pageIndex + 1}/${pages.size}", fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1,
                        modifier = Modifier.widthIn(max = 124.dp), overflow = TextOverflow.Ellipsis)
                }
                HorizontalPager(state = pager, gestureInclusion = edge, userScrollEnabled = false,
                    modifier = Modifier.fillMaxWidth().weight(1f).headerPaging(edgePixels, directDrag, childOwnsGesture = { page == 3 && seekGestureActive })) { virtual ->
                    val id = pages[virtual % pages.size]
                    if (id == 0) ControlScreen(state.copy(controlsReady = canAct), adjust, link, mute, playback,
                        embedded = true, autoIncrease = { send(Command.AUTO_INCREASE, value = status?.autoIncrease != true) },
                        scrollState = powerScroll,
                        deviceConnection = { device, connected -> send(Command.OUTPUT_CONNECTION, item = device, value = connected) },
                        autoInterval = { channel, seconds -> send(Command.AUTO_INTERVAL, channel = channel, minutes = seconds) },
                        autoLink = { send(Command.AUTO_LINK, value = status?.autoIncreaseLinked != true) },
                        sleep = { minutes ->
                            if (status?.timerAcknowledgment?.accepted == false) { showWakeSettings = false; scope.launch { pager.animateScrollToPage(pages.size * 1000 + pages.indexOf(2).coerceAtLeast(0)) } }
                            else send(Command.SLEEP_TIMER, minutes = minutes)
                        },
                        wakeToggle = {
                            val w = status?.wake
                            if (status?.timerAcknowledgment?.accepted == false || w == null || !w.configured || !w.canArm || (w.mode == "file" && !w.fileReady)) showTimers()
                            else wake(w.atMillis == null, w.hour, w.minute, w.mode,
                                if (w.useCurrentPowers) null else w.powerA, if (w.useCurrentPowers) null else w.powerB)
                        })
                    else {
                        val list = when (id) { 1 -> activityScroll; 2 -> timerScroll; 3 -> playerScroll; else -> generatorScroll }
                        LazyColumn(state = list, modifier = Modifier.fillMaxSize().testTag("page-$id"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            item("controls-$id") {
                                Column(Modifier.width(152.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val mode = when (id) { 1 -> "activity"; 3 -> "file"; 4 -> "generator"; else -> null }
                                    if (mode != null) Text(sourceState(status, mode), fontSize = 11.sp)
                                    when (id) {
                                        1 -> {
                                            EyeControl(status, canAct && id == page, option)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SymbolButton(if (status?.source == "activity" && status.playing) R.drawable.pause else R.drawable.play,
                                                    sourceLabel(status, "activity"), canAct) { send(Command.SOURCE_PLAYBACK, "activity", value = !(status?.source == "activity" && status.playing)) }
                                                SymbolButton(R.drawable.replay, "Restart activity", canAct) { send(Command.RESTART_ACTIVITY) }
                                            }
                                            ModeRateControl(status, "activity", canAct, modeSpeed)
                                            if (Features.ACTIVITY_PROBABILITY in capabilities) {
                                                Text("Random change probability", fontSize = 11.sp)
                                                NumberControl(String.format(Locale.US, "%.2f", (status?.activityProbability ?: 0) / 100.0), canAct,
                                                    { option(Command.ACTIVITY_PROBABILITY, ((status?.activityProbability ?: 0) - 1).coerceAtLeast(0), null) },
                                                    { option(Command.ACTIVITY_PROBABILITY, ((status?.activityProbability ?: 0) + 1).coerceAtMost(100), null) }, label = "random change probability")
                                            }
                                        }
                                        2 -> TimerControls(state.copy(namesVisible = visibleNames), canAct, { send(Command.SLEEP_TIMER, minutes = it) }, wake,
                                            showWakeSettings, { showWakeSettings = it }, { version, accepted ->
                                                send(Command.TIMER_ACKNOWLEDGMENT, item = version, value = accepted)
                                            })
                                        3 -> {
                                            EyeControl(status, canAct && id == page, option)
                                            Text(if (status?.source != "file") "No file active" else if (visibleNames) status.currentFileName ?: "Player file" else "Player file", fontSize = 12.sp,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            ProgressReadout(state)
                                            SeekBar(state.copy(controlsReady = canAct), seekPosition) { seekGestureActive = it }
                                            val speed = status?.playbackSpeedPercent
                                            ModeRateControl(status, "file", canAct, modeSpeed)
                                            if (Features.MODE_RATES !in capabilities && Features.TRANSPORT in capabilities && speed != null) NumberControl("${speed / 100f}×", canAct,
                                                { option(Command.PLAYBACK_SPEED, (speed - 25).coerceAtLeast(25), null) },
                                                { option(Command.PLAYBACK_SPEED, (speed + 25).coerceAtMost(400), null) }, label = "playback speed")
                                            Row {
                                                SymbolButton(if (status?.playing == true) R.drawable.pause else R.drawable.play,
                                                    if (status?.playing == true) "Pause" else "Play", canAct && status?.ready == true, playback)
                                                IconButton(onClick = { send(Command.SEEK, direction = -1) }, enabled = canAct && status?.seekable == true,
                                                    modifier = Modifier.size(48.dp).semantics { contentDescription = "Back ten seconds" }) { Text("−10") }
                                                IconButton(onClick = { send(Command.SEEK, direction = 1) }, enabled = canAct && status?.seekable == true,
                                                    modifier = Modifier.size(48.dp).semantics { contentDescription = "Forward ten seconds" }) { Text("+10") }
                                            }
                                            if (Features.FILES in capabilities) Text("Recent files", fontSize = 12.sp)
                                        }
                                        4 -> {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SymbolButton(if (status?.source == "generator" && status.playing) R.drawable.pause else R.drawable.play,
                                                    sourceLabel(status, "generator"), canAct) { send(Command.SOURCE_PLAYBACK, "generator", value = !(status?.source == "generator" && status.playing)) }
                                                SymbolButton(R.drawable.casino, "Random", canAct) { send(Command.GENERATOR_RANDOM) }
                                            }
                                            ModeRateControl(status, "generator", canAct, modeSpeed)
                                            PageButton(if (status?.generator?.automatic == true) "Auto change: On" else "Auto change: Off", canAct) {
                                                send(Command.GENERATOR_AUTO, value = status?.generator?.automatic != true)
                                            }
                                            listOf(0, 1).forEach { channel ->
                                                val speed = if (channel == 0) status?.generator?.speedA else status?.generator?.speedB
                                                val effective = if (channel == 0) status?.generator?.effectiveA else status?.generator?.effectiveB
                                                Text("${if (channel == 0) "A" else "B"} base speed", fontSize = 12.sp)
                                                effective?.let { Text(String.format(Locale.US, "Effective %.2f cycles/s", it), fontSize = 10.sp) }
                                                NumberControl(String.format(Locale.US, "%.1f", speed ?: 0.0), canAct,
                                                    { send(Command.GENERATOR_SPEED, channel = channel, direction = -1) },
                                                    { send(Command.GENERATOR_SPEED, channel = channel, direction = 1) }, label = "speed ${if (channel == 0) "A" else "B"}")
                                            }
                                        }
                                    }
                                }
                            }
                            if (id == 1 || (id == 3 && Features.FILES in capabilities)) {
                                val kind = if (id == 1) "activities" else "files"
                                val entries = state.catalogs[kind]?.items.orEmpty().let { entries ->
                                    if (id == 3 && status?.source == "file" && status.playing) entries.sortedBy { if (it.id == status.currentFileId) 0 else 1 } else entries
                                }
                                if (entries.isEmpty()) item("empty") { Text(if (kind in state.catalogErrors) "List unavailable" else "Loading list…", fontSize = 11.sp) }
                                if (kind in state.catalogErrors) item("retry") { PageButton("Retry list", canAct) { catalog(kind, 0) } }
                                items(entries, key = { it.id }) { item ->
                                    Box(Modifier.width(152.dp)) {
                                        val playing = status?.playing == true && status.muted != true &&
                                            ((id == 1 && status.source == "activity" && item.id == status.activityId) ||
                                             (id == 3 && status.source == "file" && item.id == status.currentFileId))
                                        val selected = if (id == 1) item.id == status?.activityId
                                            else item.id == (if (Features.SELECTION in capabilities) status?.selectedFileId else status?.currentFileId)
                                        PageButton((if (playing) "▶ " else "") + entryName(state.copy(namesVisible = visibleNames), item),
                                            canAct && item.available && kind !in state.refreshingCatalogs, item.available, active = selected, playing = playing) {
                                            if (id == 1) send(Command.SELECT_ACTIVITY, item = item.id) else send(Command.LOAD_FILE, item = item.id)
                                        }
                                    }
                                }
                                item("privacy-bottom") { Column { Spacer(Modifier.height(64.dp)); EyeControl(status, canAct && id == page, option) } }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().headerPaging(edgePixels, directDrag),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                    IconButton(onClick = mute, enabled = state.reachable && (!state.fresh || status?.muted != true || !state.pending),
                        colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics { contentDescription = if (state.fresh && status?.muted == true) "Unmute" else "Mute" }) {
                        FooterIcon(if (status?.muted == true) "muted" else "sound")
                    }
                    IconButton(onClick = { send(Command.SWAP_CHANNELS, value = status?.swapped != true) },
                        enabled = canAct && Features.SWAP in capabilities, colors = quietIconColors(Features.SWAP in capabilities, IconButtonDefaults.iconButtonColors(
                            contentColor = if (status?.swapped == true) Color(0xFF7DE4D4) else Color.White)),
                        modifier = Modifier.size(48.dp).semantics {
                            contentDescription = "Swap channels"
                            stateDescription = if (status?.swapped == true) "Swapped" else "Normal"
                        }) { Icon(painterResource(R.drawable.swap), null, Modifier.size(22.dp).testTag("footer-swap-icon")) }
                    IconButton(onClick = footerPlayback,
                        enabled = state.reachable && (!state.fresh || status?.playing == true || (status?.ready == true && !state.pending)),
                        colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics {
                            contentDescription = if (state.fresh && status?.playing == false) "Play" else "Pause"
                        }) { FooterIcon(if (state.fresh && status?.playing == false) "play" else "pause") }
                }
                Text(if (!state.reachable) "Offline" else if (state.pending) "Pending" else if (!state.fresh) "Last known" else "Ready",
                    fontSize = 8.sp, lineHeight = 10.sp, maxLines = 1, modifier = Modifier.semantics { contentDescription = "Phone connection: ${state.message}" })
            }
        }
    }
}

private fun entryName(state: WatchUiState, item: CatalogItem): String = when {
    state.status?.display?.mode == DisplayMode.DISCREET -> item.alias
    state.namesVisible -> item.name ?: "…"
    else -> "…"
}

@Composable private fun EyeControl(status: ControlStatus?, enabled: Boolean,
    option: (Command, Int, DisplayMode?) -> Unit) {
    if (Features.DISPLAY !in status?.capabilities.orEmpty()) return
    val mode = status?.display?.mode ?: DisplayMode.DISCREET
    val next = when (mode) { DisplayMode.DISCREET -> DisplayMode.TEMPORARY; DisplayMode.TEMPORARY -> DisplayMode.ALWAYS; DisplayMode.ALWAYS -> DisplayMode.DISCREET }
    IconButton(onClick = { option(Command.DISPLAY_MODE, 0, next) }, enabled = enabled,
        modifier = Modifier.size(48.dp).semantics {
            contentDescription = when (mode) {
                DisplayMode.DISCREET -> "Names hidden. Show names temporarily"
                DisplayMode.TEMPORARY -> "Names temporarily shown. Always show names"
                DisplayMode.ALWAYS -> "Always Show. Hide names"
            }
        }) { DisplayEye(mode) }
}

@Composable private fun SymbolButton(icon: Int, label: String, enabled: Boolean, click: () -> Unit) {
    IconButton(onClick = click, enabled = enabled, colors = quietIconColors(),
        modifier = Modifier.size(48.dp).semantics { contentDescription = label }) {
        Icon(painterResource(icon), null, Modifier.size(24.dp))
    }
}
@Composable private fun NumberControl(value: String, enabled: Boolean, minus: () -> Unit, plus: () -> Unit, label: String = value) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(minus, enabled = enabled, colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease $label" }) { Text("−") }
        PillText(value, modifier = Modifier.width(56.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(plus, enabled = enabled, colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase $label" }) { Text("+") }
    }
}
@Composable private fun PageButton(label: String, enabled: Boolean, appearanceAvailable: Boolean = true, active: Boolean = false, playing: Boolean = active, onClick: () -> Unit) {
    Button(onClick, enabled = enabled, colors = quietButtonColors(appearanceAvailable, ButtonDefaults.buttonColors(
        containerColor = when { playing -> Color(0xFF17574F); active -> Color(0xFF21465F); else -> Color(0xFF303030) },
        contentColor = Color.White, disabledContentColor = Color(0xFFCCCCCC), disabledContainerColor = Color(0xFF202020))), contentPadding = PaddingValues(4.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { selected = active }) { PillText(label) }
}

@Composable private fun ProgressReadout(state: WatchUiState) {
    val p = state.progress ?: PlaybackProgressEstimator { 0L }.run { sample(state.status); current(false) }
    Column {
        Text("Elapsed ${p.elapsed?.let { time(it.toDouble()) } ?: "—"}", fontSize = 12.sp, lineHeight = 14.sp)
        Text("Left ${p.remaining?.let { time(it.toDouble()) } ?: "—"}", fontSize = 12.sp, lineHeight = 14.sp)
        Text("${p.playedPercent?.let { "$it% played" } ?: "—"} · Plays: ${state.status?.filePlays ?: "—"}", fontSize = 11.sp, lineHeight = 13.sp)
    }
}

@Composable private fun TimerControls(state: WatchUiState, enabled: Boolean, sleep: (Int) -> Unit, wake: WakeAction,
    showWake: Boolean, setShowWake: (Boolean) -> Unit, acknowledge: (String, Boolean) -> Unit) {
    val status = state.status
    val acknowledgment = status?.timerAcknowledgment
    if (acknowledgment?.accepted == false) TimerAcknowledgmentContent(status, enabled, acknowledge)
    val mayActivate = enabled && acknowledgment?.accepted != false
    val hasSleep = Features.TIMER in status?.capabilities.orEmpty()
    val hasWake = Features.WAKE in status?.capabilities.orEmpty()
    if (hasSleep && hasWake) Row {
        SymbolButton(R.drawable.sleep_fade, "Sleep settings", true) { setShowWake(false) }
        SymbolButton(R.drawable.wake_sun, "Wake settings", true) { setShowWake(true) }
    }
    if ((!showWake || !hasWake) && hasSleep) {
        val active = status?.sleep
        var minutes by rememberSaveable { mutableIntStateOf(active?.selectedMinutes ?: 30) }
        var presetSelection by rememberSaveable { mutableStateOf<Int?>(null) }
        active?.remainingSeconds?.let { Text("${if (active.fading) "Fading" else "Stops in"} ${time(it.toDouble())}", fontSize = 12.sp) }
        active?.remainingSeconds?.let { seconds ->
            androidx.compose.material3.LinearProgressIndicator(progress = { (1f - seconds / (active.selectedMinutes * 60f)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
        PageButton(if (active?.remainingSeconds == null) "Start timer" else "Stop timer", enabled && (mayActivate || active?.remainingSeconds != null)) { sleep(if (active?.remainingSeconds == null) minutes else 0) }
        if (active?.remainingSeconds != null) PageButton("Restart", mayActivate) { sleep(minutes) }
        Text("Stop in:", fontSize = 12.sp)
        NumberControl("$minutes min", true, { minutes = (minutes - 1).coerceAtLeast(1); if (minutes != presetSelection) presetSelection = null }, { minutes = (minutes + 1).coerceAtMost(300); if (minutes != presetSelection) presetSelection = null })
        listOf(15, 30, 60, 90, 120, 180, 240, 300).chunked(2).forEach { presets ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { presets.forEach { preset -> Box(Modifier.weight(1f)) { PageButton("$preset min", true, active = presetSelection == preset) { minutes = preset; presetSelection = preset } } } }
        }
    } else if (hasWake) {
        val active = status?.wake
        var hour by rememberSaveable { mutableIntStateOf(active?.hour ?: 7) }
        var minute by rememberSaveable { mutableIntStateOf(active?.minute ?: 0) }
        var mode by rememberSaveable { mutableStateOf(active?.mode ?: "activity") }
        var useCurrent by rememberSaveable { mutableStateOf(active?.useCurrentPowers != false) }
        var a by rememberSaveable { mutableIntStateOf(active?.powerA ?: status?.a?.power ?: 0) }
        var b by rememberSaveable { mutableIntStateOf(active?.powerB ?: status?.b?.power ?: 0) }
        Text("A phone restart cancels Wake, including system updates.", fontSize = 10.sp)
        active?.atMillis?.let { Text("Armed ${clockTime(it)}", fontSize = 12.sp) }
        PageButton(if (active?.atMillis == null) "Arm Wake" else "Stop Wake", enabled &&
            (active?.atMillis != null || (mayActivate && active?.canArm == true && (mode != "file" || active.fileReady)))) {
            wake(active?.atMillis == null, hour, minute, mode, if (useCurrent) null else a, if (useCurrent) null else b)
        }
        Text("Start at (phone time)", fontSize = 11.sp)
        NumberControl("%02d h".format(hour), true, { hour = (hour + 23) % 24 }, { hour = (hour + 1) % 24 })
        NumberControl("%02d m".format(minute), true, { minute = (minute + 59) % 60 }, { minute = (minute + 1) % 60 })
        PageButton("Mode: ${if (mode == "file") "Player" else mode.replaceFirstChar { it.uppercase() }}", true) {
            val modes = listOf("file", "activity", "generator"); mode = modes[(modes.indexOf(mode) + 1) % modes.size]
        }
        if (mode == "file") Text("Choose Wake file on phone; starts at beginning", fontSize = 10.sp)
        if (mode == "activity") Text(if (state.namesVisible && status?.display?.mode != DisplayMode.DISCREET) active?.activityLabel ?: "Selected Wake activity" else "Selected Wake activity", fontSize = 10.sp)
        PageButton(if (useCurrent) "Use current powers" else "Custom powers", true) { useCurrent = !useCurrent }
        if (!useCurrent) {
            NumberControl("A $a", true, { a = (a - 1).coerceAtLeast(0) }, { a = (a + 1).coerceAtMost(status?.a?.limit ?: 0) })
            NumberControl("B $b", true, { b = (b - 1).coerceAtLeast(0) }, { b = (b + 1).coerceAtMost(status?.b?.limit ?: 0) })
        }
        Text("10-second ramp. Saves selection when armed.", fontSize = 10.sp)
        if (active?.canArm == false) Text("Allow Alarms & reminders on phone", fontSize = 10.sp)
        active?.result?.takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 10.sp) }
    }
    if (acknowledgment?.accepted == true) TimerAcknowledgmentContent(status, enabled, acknowledge)
}

@Composable private fun TimerAcknowledgmentContent(status: ControlStatus?, enabled: Boolean, acknowledge: (String, Boolean) -> Unit) {
    val acknowledgment = status?.timerAcknowledgment
    if (Features.TIMER_ACKNOWLEDGMENT in status?.capabilities.orEmpty() && acknowledgment != null) {
        Text(acknowledgment.warning, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.Checkbox(checked = acknowledgment.accepted, enabled = enabled,
                onCheckedChange = { acknowledge(acknowledgment.version, it) },
                modifier = Modifier.semantics { contentDescription = "Accept Sleep/Wake risks" })
            Text(acknowledgment.checkbox, fontSize = 11.sp, modifier = Modifier.weight(1f))
        }
    }
}

private fun sourceLabel(status: ControlStatus?, source: String) = if (status?.source == source && status.playing) "Pause" else "Play"
private fun clockTime(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
private fun time(seconds: Double): String {
    val whole = seconds.coerceAtLeast(0.0).toLong()
    return if (whole >= 3600) "%d:%02d:%02d".format(whole / 3600, whole / 60 % 60, whole % 60)
        else "%d:%02d".format(whole / 60, whole % 60)
}

@Composable private fun FooterIcon(kind: String) {
    Canvas(Modifier.size(22.dp).testTag("footer-$kind-icon")) {
        val white = Color.White
        val stroke = 2.dp.toPx()
        when (kind) {
            "pause" -> {
                drawRect(white, Offset(size.width * .2f, size.height * .18f), Size(size.width * .2f, size.height * .64f))
                drawRect(white, Offset(size.width * .6f, size.height * .18f), Size(size.width * .2f, size.height * .64f))
            }
            "stop" -> drawRoundRect(white, Offset(size.width * .2f, size.height * .2f),
                Size(size.width * .6f, size.height * .6f), androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()))
            "play" -> drawPath(Path().apply {
                moveTo(size.width * .25f, size.height * .15f); lineTo(size.width * .85f, size.height * .5f)
                lineTo(size.width * .25f, size.height * .85f); close()
            }, white)
            else -> {
                drawPath(Path().apply {
                    moveTo(size.width * .12f, size.height * .35f); lineTo(size.width * .35f, size.height * .35f)
                    lineTo(size.width * .6f, size.height * .12f); lineTo(size.width * .6f, size.height * .88f)
                    lineTo(size.width * .35f, size.height * .65f); lineTo(size.width * .12f, size.height * .65f); close()
                }, white, style = Stroke(stroke))
                if (kind == "muted") drawLine(white, Offset(size.width * .75f, size.height * .35f),
                    Offset(size.width * .95f, size.height * .65f), stroke, StrokeCap.Round)
                else drawArc(white, -65f, 130f, false, Offset(size.width * .5f, size.height * .2f),
                    Size(size.width * .45f, size.height * .6f), style = Stroke(stroke))
            }
        }
    }
}

@Composable private fun SeekBar(state: WatchUiState, seek: (String, Int) -> Unit, gestureActive: (Boolean) -> Unit = {}) {
    val status = state.status
    val duration = status?.durationSeconds?.takeIf { it.isFinite() && it > 0 }
    val token = status?.sourceToken
    val enabled = state.controlsReady && status?.seekable == true && duration != null &&
        token != null && Features.TRANSPORT in status.capabilities
    val gestureChanged by rememberUpdatedState(gestureActive)
    var draft by remember(token, enabled) { mutableStateOf<Float?>(null) }
    val current = ((state.progress?.elapsed?.toDouble() ?: status?.positionSeconds ?: 0.0) /
        (duration ?: 1.0) * 1000).toFloat().coerceIn(0f, 1000f)
    androidx.compose.material3.Slider(value = draft ?: current, enabled = enabled,
        onValueChange = { draft = it }, valueRange = 0f..1000f,
        onValueChangeFinished = {
            val target = draft
            draft = null
            if (enabled && target != null && token != null) seek(token, target.toInt().coerceIn(0, 1000))
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pointerInput(enabled) {
            if (enabled) awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                gestureChanged(true)
                try {
                    while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) { }
                } finally { gestureChanged(false) }
            }
        }.testTag("playback-seek").semantics {
            contentDescription = "Playback position"
        })
    if (draft != null && duration != null) Text("Seek: ${time(duration * draft!! / 1000)}", fontSize = 10.sp)
}


@Composable internal fun DeviceConnections(state: WatchUiState, connect: (String, Boolean) -> Unit) {
    val status = state.status ?: return
    if (Features.OUTPUTS !in status.capabilities) return
    if (status.outputs.isEmpty()) Text("Set up device on phone", fontSize = 10.sp)
    status.outputs.forEach { output ->
        key(output.id) {
            Text(output.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val active = output.state != "disconnected"
            val description = when (output.state) {
                "scanning" -> "Searching"
                "connecting" -> "Connecting"
                "setting_up" -> "Setting up"
                "connected" -> "Connected"
                else -> "Disconnected"
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(description, fontSize = 10.sp)
                if (output.state == "connected") {
                    OutputBatteryIcon(output.batteryPercent)
                    Text(output.batteryPercent?.let { "$it%" } ?: "—", fontSize = 10.sp)
                }
            }
            val actionLabel = if (active) "Disconnect" else "Connect"
            Button(onClick = { connect(output.id, !active) },
                enabled = if (active) state.reachable else state.controlsReady && output.canConnect,
                colors = quietButtonColors(active || output.canConnect),
                contentPadding = PaddingValues(4.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                    contentDescription = "$actionLabel ${output.label}"
                    stateDescription = description
                }) {
                Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                PillText(actionLabel)
            }
            output.error?.let { Text(it, fontSize = 10.sp) }
        }
    }
}

private fun sourceState(status: ControlStatus?, mode: String): String = when {
    status == null -> "Awaiting phone"
    status.source != mode -> "Inactive"
    !status.playing -> "Paused"
    status.muted -> "Muted"
    else -> "Playing"
}

@Composable private fun ModeRateControl(status: ControlStatus?, mode: String, enabled: Boolean, set: (String, Int) -> Unit) {
    if (Features.MODE_RATES !in status?.capabilities.orEmpty()) return
    val rates = status?.modeRates ?: return
    val percent = when (mode) { "file" -> rates.file; "activity" -> rates.activity; else -> rates.generator }
    val editable = enabled && (mode != "file" || rates.fileEditable)
    Text(if (mode == "generator") "Overall speed" else "Speed", fontSize = 11.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { set(mode, (percent - 25).coerceAtLeast(25)) }, enabled = editable && percent > 25,
            colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics { contentDescription = "Decrease $mode speed" }) { Text("−") }
        Button(onClick = { set(mode, 100) }, enabled = editable,
            colors = quietButtonColors(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303030), contentColor = Color.White,
                disabledContentColor = Color(0xFFCCCCCC))), contentPadding = PaddingValues(0.dp),
            modifier = Modifier.width(56.dp).height(48.dp).semantics { contentDescription = "Reset $mode speed to 1×" }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                PillText(String.format(Locale.US, "%.2f×", percent / 100.0), modifier = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center)
                Icon(painterResource(R.drawable.replay), null, Modifier.size(12.dp))
            }
        }
        IconButton(onClick = { set(mode, (percent + 25).coerceAtMost(400)) }, enabled = editable && percent < 400,
            colors = quietIconColors(), modifier = Modifier.size(48.dp).semantics { contentDescription = "Increase $mode speed" }) { Text("+") }
    }
    if (mode == "file" && !rates.fileEditable) Text("External sync controls speed", fontSize = 10.sp)
}

@Composable private fun OutputBatteryIcon(percent: Int?) {
    Icon(painterResource(R.drawable.battery), contentDescription = percent?.let {
        "Output device battery $it percent"
    } ?: "Output device battery unknown", modifier = Modifier.size(16.dp))
}

@Composable internal fun AutoIntervalControls(state: WatchUiState, set: (Int, Int) -> Unit, toggleLink: () -> Unit = {}) {
    val choices = (5..300 step 5).toList() + listOf(600, 900, 1200, 1800, 2700, 3600)
    val enabled = state.controlsReady && state.fresh && !state.pending
    state.status?.autoIncreaseLinked?.let { linked ->
        IconButton(onClick = toggleLink, enabled = enabled, modifier = Modifier.size(48.dp).semantics {
            contentDescription = if (linked) "Unlink Auto increase" else "Link Auto increase"
            stateDescription = if (linked) "Linked" else "Unlinked"
        }) { ChannelChain(linked) }
    }
    for (channel in 0..1) {
        val seconds = (if (channel == 0) state.status?.autoIntervalA else state.status?.autoIntervalB) ?: continue
        Text("Auto increase ${if (channel == 0) "A" else "B"}", fontSize = 10.sp)
        NumberControl(if (seconds >= 300) "${seconds / 60} min" else "$seconds s", enabled,
            { set(channel, choices.lastOrNull { it < seconds } ?: choices.first()) },
            { set(channel, choices.firstOrNull { it > seconds } ?: choices.last()) }, label = "auto increase interval ${if (channel == 0) "A" else "B"}")
    }
}
