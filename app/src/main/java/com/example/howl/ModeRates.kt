package com.example.howl

/** A rate advances pattern position, never electrical frequency, power, or timer clocks. */
object RatePolicy {
    fun valid(value: Float): Float = if (value.isFinite()) value.coerceIn(.25f, 4f) else 1f
    fun effective(base: Double, multiplier: Float): Double = base * valid(multiplier)
    fun migration(saved: Map<String, String>): Map<String, Float> {
        val previous = valid(saved["player_playback_speed"]?.toFloatOrNull() ?: 1f)
        return listOf("activity_playback_speed", "generator_playback_speed").associateWith { key ->
            valid(saved[key]?.toFloatOrNull() ?: previous)
        }
    }
}

object ModeRates {
    fun preference(mode: String): Preference<Float> = when (mode) {
        "file" -> Prefs.playerPlaybackSpeed
        "activity" -> Prefs.activityPlaybackSpeed
        "generator" -> Prefs.generatorPlaybackSpeed
        else -> throw IllegalArgumentException("Unsupported speed mode")
    }
    fun mode(source: PulseSource?): String? = when (source) {
        ActivityHost -> "activity"
        Generator -> "generator"
        is HWLPulseSource, is FunscriptPulseSource -> "file"
        else -> null
    }
    fun editable(mode: String): Boolean = !(mode == "file" && Player.playerState.value.activePulseSource?.latencyCompensation == true)
    fun set(mode: String, value: Float) {
        require(editable(mode)) { "Speed follows external synchronization" }
        preference(mode).apply { this.value = RatePolicy.valid(value); save() }
        if (mode == ModeRates.mode(Player.playerState.value.activePulseSource)) Player.refreshRate()
        if (mode == "generator") Generator.updateInfo()
    }
    fun timeline(source: PulseSource?): Double = when {
        source?.latencyCompensation == true -> 1.0
        source === ActivityHost && !ActivityHost.currentActivity.value.type.isCalibration -> RatePolicy.valid(Prefs.activityPlaybackSpeed.value).toDouble()
        source is HWLPulseSource || source is FunscriptPulseSource -> RatePolicy.valid(Prefs.playerPlaybackSpeed.value).toDouble()
        else -> 1.0 // Generator scales phase locally; Manual and calibration use real time.
    }
}
