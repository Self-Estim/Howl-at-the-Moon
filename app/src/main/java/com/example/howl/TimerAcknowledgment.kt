package com.example.howl

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Phone-owned consent; wording changes invalidate acceptance, including old armed timers. */
object TimerAcknowledgment {
    const val VERSION = "sleep-wake-injury-2"
    const val WARNING = "Warning: During sleep, electrodes and wires can migrate, become disconnected, entangle or strangulate body parts, creating unexpected results and risks of injury to areas which may have become desensitized/numb, making a user unable to feel the injury as it becomes more serious through the night. Conductive gels can also dry, creating unexpected results and risks of injury. Use Sleep or Wake features at your own risk."
    const val CHECKBOX = "I have read, understand, and accept these risks and agree to hold the app and device developers harmless if I experience adverse results and/or injury."
    private val store get() = HowlApp.context.getSharedPreferences("timer_acknowledgment", Context.MODE_PRIVATE)
    private val revision = MutableStateFlow(0)
    val changes = revision.asStateFlow()
    fun accepted() = store.getString("version", null) == VERSION
    fun set(accepted: Boolean, version: String = VERSION) {
        require(version == VERSION)
        if (!accepted || !accepted()) {
            SleepTimer.set(0)
            WakeTimer.cancel()
        }
        check(store.edit().putString("version", if (accepted) VERSION else "").commit())
        revision.value++
    }
    fun requireAccepted() { check(accepted()) { "Read and accept Sleep/Wake risks first" } }
    fun initialize() { if (!accepted()) { SleepTimer.set(0); WakeTimer.cancel() } }
}
