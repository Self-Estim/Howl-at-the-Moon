package com.example.howl

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PhonePrivacyMode { DISCREET, ALWAYS }

/** No Wear types, transport, timers, or file-history dependency. */
class PhoneNamePolicy {
    private var temporary = false
    fun reveal() { temporary = true }
    fun hide() { temporary = false }
    fun visible(mode: PhonePrivacyMode) = mode == PhonePrivacyMode.ALWAYS || temporary
}

object PhonePrivacy {
    private val policy = PhoneNamePolicy()
    private val revision = MutableStateFlow(0)
    val changes = revision.asStateFlow()
    fun namesVisible() = policy.visible(Prefs.phonePrivacyMode.value)
    fun set(mode: PhonePrivacyMode) {
        policy.hide()
        Prefs.phonePrivacyMode.apply { value = mode; save() }
        revision.value++
    }
    fun reveal() { policy.reveal(); revision.value++ }
    fun background() { policy.hide(); revision.value++ }
    fun activityLabel(type: ActivityType, visible: Boolean) = if (visible) type.displayName else "Activity ${type.ordinal + 1}"
}
