package com.example.howl

import kotlinx.serialization.Serializable

@Serializable
data class WakeChannel(val amp: String, val freq: String, val minAmp: Double, val maxAmp: Double,
                       val minFreq: Double, val maxFreq: Double, val speed: Double)

/** A frozen, phone-local selection. Document URIs never cross the watch interface. */
@Serializable
data class WakeSelection(val mode: String, val label: String, val uri: String = "",
                         val activity: String = "", val pattern: Int? = null,
                         val options: Map<String, String> = emptyMap(),
                         val channels: List<WakeChannel> = emptyList(), val speed: Float = 1f)

@Serializable
data class WakePlan(val id: String, val atMillis: Long, val boot: Int, val selection: WakeSelection,
                    val powerA: Int, val powerB: Int, val useCurrentPowers: Boolean = true)

/** Phone-owned setup state. The optional watch adapter maps this to its wire contract. */
data class WakeSettings(val atMillis: Long? = null, val hour: Int = 7, val minute: Int = 0,
    val mode: String = "activity", val powerA: Int = 0, val powerB: Int = 0,
    val fileReady: Boolean = false, val canArm: Boolean = false, val result: String = "",
    val configured: Boolean = false, val useCurrentPowers: Boolean = true, val activityLabel: String? = null)

/** Pure admission rule: an alarm is never a deferred playback queue. */
fun wakeAdmission(plan: WakePlan, now: Long, boot: Int, playing: Boolean, muted: Boolean,
                  outputReady: Boolean): String? = when {
    plan.boot != boot -> "Phone restart cancelled Wake"
    now < plan.atMillis -> "Wake is not due"
    now - plan.atMillis > 30_000 -> "Wake missed its start time"
    playing -> "Wake skipped: playback is already running"
    muted -> "Wake skipped: output is muted"
    !outputReady -> "Wake skipped: output unavailable"
    else -> null
}

/** Independent ten-second wake envelope; ordinary Gentle start can be absent or disabled. */
class WakeEnvelope(private val clock: () -> Long) {
    private var start: Long? = null
    @Synchronized fun begin() { start = null; active = true }
    @Volatile var active = false; private set
    @Synchronized fun cancel() { active = false; start = null }
    @Synchronized fun gain(): Float {
        if (!active) return 1f
        val now = clock()
        val began = start ?: now.also { start = it }
        val x = ((now - began).coerceIn(0, 10_000) / 10_000.0)
        if (x >= 1) active = false
        return (x * x * (3 - 2 * x)).toFloat()
    }
}
