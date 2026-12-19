package com.example.howl

import android.os.SystemClock
import dev.control.contract.DisplayMode
import dev.control.contract.DisplayPolicy
import dev.control.contract.DisplayStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Phone-owned privacy selection shared by every phone and watch name display. */
object WatchDisplay {
    private var policy: DisplayPolicy? = null
    private var phoneVisible = false
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()
    fun initialize() {
        if (policy != null) return
        val store = ControllerLocal.store
        val saved = store.getString("shared_privacy_mode", null)
        val initial = if (saved != null) {
            if (saved == "ALWAYS") DisplayMode.ALWAYS else DisplayMode.DISCREET
        } else DisplayPolicy.migrate(Prefs.phonePrivacyMode.value == PhonePrivacyMode.ALWAYS,
            store.getString("display_mode", "DISCREET") == "ALWAYS")
        check(store.edit().putString("shared_privacy_mode", initial.name).commit())
        policy = DisplayPolicy(SystemClock::elapsedRealtime, initial) { mode ->
            check(store.edit().putString("shared_privacy_mode", mode.name).commit())
        }.also { if (phoneVisible) it.phoneForeground() }
        revision.value++
    }
    private inline fun change(action: (DisplayPolicy) -> Unit) {
        val current = policy ?: return
        val before = current.revision
        action(current)
        if (before != current.revision) revision.value++
    }
    val epoch get() = policy?.revision ?: 0L
    fun status(): DisplayStatus {
        var result = DisplayStatus()
        change { result = it.status() }
        return result
    }
    fun showsNames(): Boolean = Prefs.watchControl.value && (policy?.showsNames() == true)
    fun view(id: String, page: Int) = change { it.enter(id, page) }
    fun close() = change { it.close() }
    fun set(mode: DisplayMode) = change { it.set(mode) }
    fun setFromPhone(mode: DisplayMode) = change { it.setFromPhone(mode) }
    fun foreground() { phoneVisible = true; change { it.phoneForeground() } }
    fun background() { phoneVisible = false; change { it.phoneBackground() } }
}
