package com.example.howl

/** Saved phone-owned choices, shared by both interfaces. Toggling never changes power. */
object PowerLinks {
    fun manual(linked: Boolean) {
        Prefs.powerChannelsLinked.value = linked
        Prefs.powerChannelsLinked.save()
    }
    fun automatic(linked: Boolean) {
        MainOptions.resetAutoIncreaseClock()
        Prefs.powerAutoIncreaseLinked.value = linked
        Prefs.powerAutoIncreaseLinked.save()
        if (linked) {
            Prefs.powerAutoIncrementDelayB.value = Prefs.powerAutoIncrementDelayA.value
            Prefs.powerAutoIncrementDelayB.save()
        }
        MainOptions.resetAutoIncreaseClock()
    }
    fun initialize() {
        if (Prefs.powerAutoIncreaseLinked.value) {
            Prefs.powerAutoIncrementDelayB.value = Prefs.powerAutoIncrementDelayA.value
            Prefs.powerAutoIncrementDelayB.save()
        }
        MainOptions.resetAutoIncreaseClock()
    }
}
