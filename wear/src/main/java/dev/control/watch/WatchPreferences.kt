package dev.control.watch

import android.content.Context
import android.annotation.SuppressLint
import dev.control.contract.ProgressMode
import dev.control.contract.CatalogPage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class SavedNavigation(val page: Int = 0, val scroll: Map<String, List<Int>> = emptyMap(),
    val closedAt: Long = 0, val boot: Int = -1)

@Serializable data class SavedActivities(val revision: Long, val page: CatalogPage)

/** Only local choices. Remote playback/mute/automatic settings must always come from the phone. */
class WatchPreferences(private val context: Context) {
    private fun boot() = android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1)
    fun navigation(phone: String): SavedNavigation? = runCatching {
        Json.decodeFromString<SavedNavigation>(store.getString("navigation_$phone", "")!!)
    }.getOrNull()?.takeIf { it.boot == boot() && android.os.SystemClock.elapsedRealtime() - it.closedAt in 0..300_000L }
    fun saveNavigation(phone: String, navigation: SavedNavigation) {
        store.edit().putString("navigation_$phone", Json.encodeToString(navigation.copy(
            closedAt = android.os.SystemClock.elapsedRealtime(), boot = boot()))).apply()
    }
    private val store = context.getSharedPreferences("watch_preferences", Context.MODE_PRIVATE)
    fun activities(phone: String) = runCatching {
        Json.decodeFromString<SavedActivities>(store.getString("activities_$phone", "")!!)
    }.getOrNull()
    fun saveActivities(phone: String, revision: Long, page: CatalogPage) {
        val value = Json.encodeToString(SavedActivities(revision, page))
        if (store.getString("activities_$phone", null) != value)
            store.edit().putString("activities_$phone", value).apply()
    }
    fun linked(phone: String) = store.getBoolean("linked_$phone", false)
    @SuppressLint("ApplySharedPref", "UseKtx") // Memory updates immediately; persist without blocking watch gestures.
    fun setLinked(phone: String, value: Boolean) {
        store.edit().putBoolean("linked_$phone", value).apply()
    }
    fun progressMode() = runCatching {
        ProgressMode.valueOf(store.getString("progress_mode", ProgressMode.ELAPSED.name)!!)
    }.getOrDefault(ProgressMode.ELAPSED)
    @SuppressLint("ApplySharedPref", "UseKtx")
    fun setProgressMode(mode: ProgressMode) { store.edit().putString("progress_mode", mode.name).apply() }
}
