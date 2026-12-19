package com.example.howl

val longerAutoIncreaseMinutes = listOf(5, 10, 15, 20, 30, 45, 60)
fun setAutoIncreaseInterval(channel: Int, seconds: Int) {
    require(channel in 0..1 && (seconds in 5..300 || seconds in longerAutoIncreaseMinutes.map { it * 60 }))
    MainOptions.resetAutoIncreaseClock()
    val channels = if (Prefs.powerAutoIncreaseLinked.value) 0..1 else channel..channel
    for (selected in channels) (if (selected == 0) Prefs.powerAutoIncrementDelayA else Prefs.powerAutoIncrementDelayB)
        .apply { value = seconds; save() }
    MainOptions.resetAutoIncreaseClock()
}
