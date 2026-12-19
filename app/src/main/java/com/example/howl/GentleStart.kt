package com.example.howl

import android.os.SystemClock

/** Phone-owned output envelope, shared by every playback source and remote. */
object GentleStart {
    private val fade = GeneralStartRamp(SystemClock::elapsedRealtime)

    @Synchronized fun begin() {
        val state = MainOptions.state.value
        fade.arm(Prefs.powerGentleStart.value, state.channelAPower, state.channelBPower)
    }

    @Synchronized fun outputGain(muted: Boolean): Float = fade.gain(muted)
}
