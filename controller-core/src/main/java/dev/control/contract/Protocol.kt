package dev.control.contract

import kotlinx.serialization.Serializable
import kotlinx.serialization.Required
import kotlinx.serialization.json.Json

object ControlProtocol {
    const val VERSION = 1
    const val REQUEST_PATH = "/control/v1/request"
    const val RESPONSE_PATH = "/control/v1/response"
    const val CAPABILITY = "control_host_v1"
    const val FRESH_MS = 3_000L
    // Display continuity is separate from the short, single-use command authorization.
    const val DISPLAY_LEASE_MS = 15_000L
    const val MAX_BYTES = 8_192
    val json = Json { ignoreUnknownKeys = true }
}

@Serializable
enum class Command {
    OPEN, STATUS, ADJUST, MUTE, PLAYBACK, CLOSE,
    CATALOG, SELECT_ACTIVITY, RESTART_ACTIVITY, SOURCE_PLAYBACK, SLEEP_TIMER,
    LOAD_FILE, SEEK, GENERATOR_RANDOM, GENERATOR_AUTO, GENERATOR_SPEED,
    ACTIVITY_PROBABILITY, DISPLAY_MODE, SWAP_CHANNELS, AUTO_INCREASE, SEEK_POSITION, PLAYBACK_SPEED,
    OUTPUT_CONNECTION, WAKE_TIMER, MODE_SPEED, TIMER_ACKNOWLEDGMENT, AUTO_INTERVAL, POWER_LINK, AUTO_LINK
}

object Features {
    const val MODE_RATES = "mode_rates"
    const val TIMER_ACKNOWLEDGMENT = "timer_acknowledgment"
    const val SELECTION = "selected_items"
    const val POWER_LINK = "power_link"
    const val AUTO_LINK = "auto_link"
    const val AUTO_INTERVAL = "auto_interval"
    const val WAKE = "wake_timer"
    const val ACTIVITIES = "activities"
    const val TIMER = "sleep_timer"
    const val FILES = "recent_files"
    const val SEEK = "seek"
    const val GENERATOR = "generator"
    const val ACTIVITY_PROBABILITY = "activity_probability"
    const val DISPLAY = "display_mode"
    const val TRANSPORT = "playback_controls"
    const val SWAP = "swap_channels"
    const val OUTPUTS = "output_connection"
    fun required(command: Command): String? = when (command) {
        Command.MODE_SPEED -> MODE_RATES
        Command.TIMER_ACKNOWLEDGMENT -> TIMER_ACKNOWLEDGMENT
        Command.POWER_LINK -> POWER_LINK
        Command.AUTO_LINK -> AUTO_LINK
        Command.AUTO_INTERVAL -> AUTO_INTERVAL
        Command.WAKE_TIMER -> WAKE
        Command.SELECT_ACTIVITY, Command.RESTART_ACTIVITY -> ACTIVITIES
        Command.SLEEP_TIMER -> TIMER
        Command.LOAD_FILE -> FILES
        Command.SEEK -> SEEK
        Command.GENERATOR_RANDOM, Command.GENERATOR_AUTO, Command.GENERATOR_SPEED -> GENERATOR
        Command.ACTIVITY_PROBABILITY -> ACTIVITY_PROBABILITY
        Command.DISPLAY_MODE -> DISPLAY
        Command.AUTO_INCREASE, Command.SEEK_POSITION, Command.PLAYBACK_SPEED -> TRANSPORT
        Command.SWAP_CHANNELS -> SWAP
        Command.OUTPUT_CONNECTION -> OUTPUTS
        else -> null
    }
}

@Serializable
data class ControlRequest(
    val id: String,
    @Required val version: Int = ControlProtocol.VERSION,
    val session: String,
    val sequence: Long,
    val grant: String = "",
    val command: Command,
    val channel: Int = 0,
    val direction: Int = 0,
    val linked: Boolean = false,
    val value: Boolean? = null,
    val target: String = "",
    val item: String = "",
    val offset: Int = 0,
    val minutes: Int = 0,
    val percent: Int = 0,
    val positionPermille: Int = 0,
    val displayMode: DisplayMode? = null,
    val page: Int = -1,
    val view: String = "",
    val viewRevision: Long = 0,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 0,
    val wakeMode: String = "activity",
    val wakePowerA: Int? = null,
    val wakePowerB: Int? = null,
)

@Serializable
data class ChannelStatus(val power: Int, val limit: Int, val step: Int)

@Serializable
data class ControlStatus(
    val a: ChannelStatus,
    val b: ChannelStatus,
    val muted: Boolean,
    val playing: Boolean,
    val ready: Boolean,
    val autoIncrease: Boolean = false,
    val positionSeconds: Double = 0.0,
    val appName: String? = null,
    val activityName: String? = null,
    val capabilities: List<String> = listOf("adjust", "linked", "mute", "playback"),
    val source: String = "other",
    val durationSeconds: Double? = null,
    val seekable: Boolean = false,
    val activityId: String? = null,
    val generator: GeneratorStatus? = null,
    val sleep: SleepStatus? = null,
    val activityProbability: Int? = null,
    val display: DisplayStatus? = null,
    val catalogRevision: Long = 0,
    val swapped: Boolean? = null,
    val playbackRate: Double? = null,
    val sourceToken: String? = null,
    val playbackSpeedPercent: Int? = null,
    val outputs: List<OutputConnectionStatus> = emptyList(),
    val wake: WakeStatus? = null,
    val filePlays: Int? = null,
    val activityCatalogRevision: Long? = null,
    val modeRates: ModeRateStatus? = null,
    val timerAcknowledgment: TimerAcknowledgmentStatus? = null,
    val autoIntervalA: Int? = null,
    val autoIntervalB: Int? = null,
    val currentFileId: String? = null,
    val currentFileName: String? = null,
    val selectedFileId: String? = null,
    val powerLinked: Boolean? = null,
    val autoIncreaseLinked: Boolean? = null,
)

@Serializable data class ModeRateStatus(val file: Int = 100, val activity: Int = 100,
    val generator: Int = 100, val fileEditable: Boolean = true)
@Serializable data class TimerAcknowledgmentStatus(val version: String, val warning: String,
    val checkbox: String, val accepted: Boolean = false)
interface ModeRateHost { fun modeSpeed(mode: String, percent: Int) }
interface TimerAcknowledgmentHost { fun acknowledgeTimers(version: String, accepted: Boolean) }
interface PowerLinkHost { fun powerLink(linked: Boolean); fun autoIncreaseLink(linked: Boolean) }
interface AutoIntervalHost { fun autoInterval(channel: Int, seconds: Int) }


@Serializable data class WakeStatus(val atMillis: Long? = null, val hour: Int = 7,
    val minute: Int = 0, val mode: String = "activity", val powerA: Int = 0,
    val powerB: Int = 0, val fileReady: Boolean = false, val canArm: Boolean = false,
    val result: String = "", val configured: Boolean = false, val useCurrentPowers: Boolean = true, val activityLabel: String? = null)

interface WakeControlHost {
    fun wakeTimer(armed: Boolean, hour: Int, minute: Int, mode: String, powerA: Int?, powerB: Int?)
}

@Serializable
data class OutputConnectionStatus(val id: String, val label: String, val state: String,
                                  val canConnect: Boolean = false, val batteryPercent: Int? = null,
                                  val error: String? = null)

/** Explicit desired state for an already configured output; never a toggle or discovery API. */
interface OutputConnectionHost { fun outputConnection(id: String, connected: Boolean) }

interface PlaybackControlsHost {
    fun autoIncrease(value: Boolean)
    fun seekPosition(sourceToken: String, permille: Int)
    fun playbackSpeed(sourceToken: String, percent: Int)
}

/** Optional explicit state assignment; a duplicate command must never toggle twice. */
interface ChannelSwapHost { fun swapChannels(value: Boolean) }

@Serializable enum class DisplayMode { DISCREET, TEMPORARY, ALWAYS }
@Serializable data class DisplayStatus(val mode: DisplayMode = DisplayMode.DISCREET,
                                      val temporaryAvailable: Boolean = false)

/** Optional presentation/settings extension; no generic preference editing API. */
interface WatchOptionsHost {
    fun watchView(view: String, page: Int)
    fun watchClosed()
    fun setDisplay(mode: DisplayMode)
    fun setActivityProbability(percent: Int)
}

@Serializable
data class GeneratorStatus(val speedA: Double, val speedB: Double, val automatic: Boolean,
                           val minSpeed: Double = 0.1, val maxSpeed: Double = 2.0,
                           val effectiveA: Double? = null, val effectiveB: Double? = null)

@Serializable
data class SleepStatus(val selectedMinutes: Int = 30, val remainingSeconds: Long? = null,
                       val expired: Boolean = false, val fading: Boolean = false)

@Serializable
data class CatalogItem(val id: String, val alias: String, val name: String? = null,
                       val available: Boolean = true)

@Serializable
data class CatalogPage(val kind: String, val items: List<CatalogItem>, val nextOffset: Int? = null)

@Serializable
data class ControlResponse(
    val id: String,
    @Required val version: Int = ControlProtocol.VERSION,
    val session: String,
    val revision: Long = 0,
    val grant: String = "",
    val status: ControlStatus? = null,
    val error: String? = null,
    val catalog: CatalogPage? = null,
)

/** Called serially by the host on its application thread. Never return sensitive names by default. */
interface ControlHost {
    fun status(): ControlStatus
    fun adjust(channel: Int, direction: Int, linked: Boolean)
    fun mute(value: Boolean)
    fun playback(value: Boolean)
    /** Changes invalidate authorizations issued before a host-side stop (e.g. timer expiry). */
    val authorizationEpoch: Long get() = 0L
}

/** Optional, fixed-function extension. Base v1 hosts remain source/wire compatible. */
interface ExtendedControlHost : ControlHost {
    fun catalog(kind: String, offset: Int): CatalogPage
    fun selectActivity(id: String)
    fun restartActivity()
    fun sourcePlayback(source: String, playing: Boolean)
    fun sleepTimer(minutes: Int) // 0 cancels; 1..300 arms/replaces; never starts playback.
    fun loadRecent(id: String)
    fun seek(direction: Int)
    fun randomGenerator()
    fun automaticGenerator(value: Boolean)
    fun speedGenerator(channel: Int, direction: Int)
}

class FileAccessRequired : RuntimeException()

/** Equal movement preserves the existing offset. A limit blocks both channels together. */
fun linkedPowers(a: ChannelStatus, b: ChannelStatus, channel: Int, direction: Int): Pair<Int, Int> {
    require(channel in 0..1 && direction in listOf(-1, 1))
    val step = (if (channel == 0) a.step else b.step).coerceIn(1, 200)
    val room = if (direction > 0) minOf(a.limit - a.power, b.limit - b.power)
               else minOf(a.power, b.power)
    val delta = minOf(step, room.coerceAtLeast(0)) * direction
    return (a.power + delta) to (b.power + delta)
}
