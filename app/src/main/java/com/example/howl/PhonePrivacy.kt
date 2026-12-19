package com.example.howl

import dev.control.contract.DisplayMode

/** Legacy preference type retained only for migration of existing installs. */
enum class PhonePrivacyMode { DISCREET, ALWAYS }

object PhonePrivacy {
    val changes get() = WatchDisplay.changes
    fun namesVisible() = WatchDisplay.status().mode != DisplayMode.DISCREET
    fun set(mode: PhonePrivacyMode) = WatchDisplay.setFromPhone(
        if (mode == PhonePrivacyMode.ALWAYS) DisplayMode.ALWAYS else DisplayMode.DISCREET)
    fun reveal() { WatchDisplay.foreground(); WatchDisplay.setFromPhone(DisplayMode.TEMPORARY) }
    fun background() = WatchDisplay.background()
    fun activityLabel(type: ActivityType, visible: Boolean) = if (visible) type.displayName else "Activity ${type.ordinal + 1}"
}
