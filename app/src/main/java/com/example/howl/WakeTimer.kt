package com.example.howl

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.os.PowerManager
import android.os.IBinder
import android.content.pm.ServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

object WakeTimer {
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()
    private fun changed() { revision.value++ }
    const val RESTART_NOTICE = "A phone restart cancels Wake, including restarts for system updates."
    private val context get() = HowlApp.context
    private val store get() = context.getSharedPreferences("wake_timer", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val alarm get() = context.getSystemService(AlarmManager::class.java)
    val envelope = WakeEnvelope(SystemClock::elapsedRealtime)
    @Volatile var lastResult: String = store.getString("result", "").orEmpty()
        private set(value) { field = value; store.edit().putString("result", value).apply() }
    @Volatile var executing = false; private set
    @Volatile private var cancellation = 0L
    @Volatile private var executingUri: String? = null
    private fun boot() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private fun pending() = PendingIntent.getBroadcast(context, 41,
        Intent(context, WakeReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun canSchedule() = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
    @Synchronized fun plan(): WakePlan? {
        val saved = store.getString("armed", null) ?: return null
        val value = runCatching { json.decodeFromString<WakePlan>(saved) }.getOrNull()
        val reason = when {
            !TimerAcknowledgment.accepted() -> "Wake cancelled: acknowledge Sleep/Wake risks"
            value == null -> "Wake selection unavailable"
            value.boot != boot() -> "Phone restart cancelled Wake"
            !canSchedule() -> "Wake cancelled: alarm permission unavailable"
            System.currentTimeMillis() - value.atMillis > 30_000 -> "Wake missed its start time"
            else -> null
        }
        if (reason != null) {
            alarm.cancel(pending())
            store.edit().remove("armed").commit()
            lastResult = reason
            changed()
            return null
        }
        return value
    }
    fun settings(): WakeSettings {
        val active = plan()
        val at = active?.atMillis?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
        val powers = MainOptions.state.value
        val useCurrent = active?.useCurrentPowers ?: store.getBoolean("current_powers", true)
        return WakeSettings(active?.atMillis,
            at?.hour ?: store.getInt("hour", 7), at?.minute ?: store.getInt("minute", 0),
            active?.selection?.mode ?: store.getString("mode", "activity")!!,
            active?.powerA ?: if (useCurrent) powers.channelAPower else store.getInt("power_a", 0),
            active?.powerB ?: if (useCurrent) powers.channelBPower else store.getInt("power_b", 0),
            selectedFile() != null || Player.currentFileUri() != null, canSchedule(), lastResult,
            configured = store.contains("hour"), useCurrentPowers = useCurrent,
            activityLabel = active?.selection?.takeIf { it.mode == "activity" }?.label
                ?: activityForNextArming().displayName)
    }
    fun selectedActivity(): ActivityType? = store.getString("activity", null)?.let { name ->
        ActivityType.entries.firstOrNull { it.name == name && !it.isCalibration }
    }
    fun selectActivity(type: ActivityType) {
        require(!type.isCalibration) { "Calibration cannot be scheduled" }
        store.edit().putString("activity", type.name).apply()
        changed()
    }
    fun activityForNextArming(): ActivityType = selectedActivity() ?: ActivityHost.currentActivity.value.type
    fun selectedFile(): String? = store.getString("file", null)
    fun references(uri: String): Boolean = uri == selectedFile() || uri == executingUri || uri == plan()?.selection?.uri
    private fun releaseUnused(uri: String?) {
        if (uri.isNullOrEmpty() || references(uri) || Player.currentFileUri() == uri || RecentFiles.entries().any { it.uri == uri }) return
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    fun selectFile(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val previous = selectedFile()
        store.edit().putString("file", uri.toString()).apply()
        releaseUnused(previous)
    }
    private fun channel(channel: GeneratorChannel): WakeChannel = channel.getInfo().let {
        WakeChannel(it.ampWaveName, it.freqWaveName, it.minAmp, it.maxAmp, it.minFreq, it.maxFreq, it.speed)
    }
    fun selection(mode: String): WakeSelection = when (mode) {
        "file" -> {
            val uri = requireNotNull(selectedFile() ?: Player.currentFileUri()) { "Choose a Wake file first" }
            val parsed = Uri.parse(uri)
            context.contentResolver.takePersistableUriPermission(parsed, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            WakeSelection(mode, parsed.getName(context), uri = uri, speed = Prefs.playerPlaybackSpeed.value)
        }
        "activity" -> {
            val type = activityForNextArming()
            require(!type.isCalibration) { "Calibration cannot be scheduled" }
            val current = ActivityHost.currentActivity.value
            val pattern = if (type == ActivityType.MILLION) {
                (current.instance as? MillionActivity)?.takeIf { current.type == type }?.patternNumber?.value
                    ?: MillionActivity().patternNumber.value
            } else null
            WakeSelection(mode, type.displayName, activity = type.name, pattern = pattern,
                options = Prefs.wakeSnapshot("activity_"), speed = Prefs.activityPlaybackSpeed.value)
        }
        "generator" -> WakeSelection(mode, "Generator", channels = listOf(channel(Generator.channelA), channel(Generator.channelB)),
            options = Prefs.wakeSnapshot("generator_"), speed = Prefs.generatorPlaybackSpeed.value)
        else -> throw IllegalArgumentException("Choose Player, Activity or Generator")
    }
    fun nextTime(hour: Int, minute: Int): Long {
        require(hour in 0..23 && minute in 0..59)
        val now = LocalDateTime.now()
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    @Synchronized fun arm(hour: Int, minute: Int, mode: String, powerA: Int, powerB: Int, useCurrentPowers: Boolean = true) {
        TimerAcknowledgment.requireAccepted()
        check(!executing) { "Wake is starting" }
        check(canSchedule()) { "Allow Alarms & reminders on the phone first" }
        val a = powerA.coerceIn(0, Prefs.powerLimitA.value)
        val b = powerB.coerceIn(0, Prefs.powerLimitB.value)
        val snapshot = WakePlan(UUID.randomUUID().toString(), nextTime(hour, minute), boot(), selection(mode), a, b, useCurrentPowers)
        val previous = plan()?.selection?.uri
        check(store.edit().putString("armed", json.encodeToString(snapshot)).commit()) { "Cannot save Wake" }
        try { alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snapshot.atMillis, pending()) }
        catch (failure: Exception) { alarm.cancel(pending()); store.edit().remove("armed").commit(); throw failure }
        store.edit().putInt("hour", hour).putInt("minute", minute).putString("mode", mode)
            .putBoolean("current_powers", useCurrentPowers).putInt("power_a", a).putInt("power_b", b).apply()
        lastResult = ""
        releaseUnused(previous)
        changed()
    }
    @Synchronized fun cancel() {
        cancellation++
        val previous = plan()?.selection?.uri
        alarm.cancel(pending())
        store.edit().remove("armed").commit()
        lastResult = "Wake cancelled"
        releaseUnused(previous)
        changed()
    }
    /** Stop/Mute during preparation wins, without disarming a future schedule. */
    @Synchronized fun interruptPreparation() { cancellation++ }
    fun refresh() { plan(); changed() }
    private fun outputReady() = OutputManager.outputs.value.any { it.ready } &&
        OutputManager.outputs.value.none { it is ConnectableOutput && !it.ready }
    private fun admitted(saved: WakePlan): String? = wakeAdmission(saved, System.currentTimeMillis(), boot(),
        Player.playerState.value.isPlaying, MainOptions.state.value.globalMute, outputReady())
    private fun report(message: String) {
        lastResult = message
        changed()
        HLog.i("Wake", message)
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel("wake_results", "Wake timer", NotificationManager.IMPORTANCE_DEFAULT))
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            notifications.notify(42, NotificationCompat.Builder(context, "wake_results")
                .setSmallIcon(R.drawable.ic_launcher_foreground).setContentTitle("Wake timer")
                .setContentText(message).setAutoCancel(true).build())
        }
    }
    suspend fun fire() {
        val cancelVersion = cancellation
        val saved = synchronized(this) {
            if (executing) return
            val hadSchedule = store.contains("armed")
            val value = plan() ?: run { if (hadSchedule) report(lastResult); return }
            if (System.currentTimeMillis() < value.atMillis) return
            executingUri = value.selection.uri.takeIf { it.isNotEmpty() }
            // Claim before doing any I/O: duplicate delivery cannot produce another start.
            check(store.edit().remove("armed").commit())
            changed()
            executing = true
            value
        }
        try {
            withTimeout(8_000) { while (!HowlApp.runtimeReady) delay(50) }
            TimerAcknowledgment.requireAccepted()
            check(cancellation == cancelVersion) { "Wake cancelled" }
            // A saved Sleep deadline can already be past after same-boot process recovery.
            // Consume that stop before admitting Wake; a still-active countdown blocks it.
            SleepTimer.expireIfDue()
            val preparedCancellation = cancellation
            check(SleepTimer.deadlineMillis() == null) { "Sleep timer is still active" }
            admitted(saved)?.let { report(it); return }
            val source = if (saved.selection.mode == "file") withContext(Dispatchers.IO) {
                Player.prepareFile(Uri.parse(saved.selection.uri), context)
            } else null
            check(saved.selection.mode != "file" || source != null) { "Wake file unavailable" }
            // A user action during file decoding wins over the scheduled action.
            admitted(saved)?.let { report(it); return }
            check(cancellation == preparedCancellation) { "Wake cancelled" }
            check(SleepTimer.deadlineMillis() == null) { "Sleep timer is still active" }
            val selected = saved.selection
            val target = when (selected.mode) {
                "file" -> requireNotNull(source)
                "activity" -> {
                    val type = ActivityType.entries.firstOrNull { it.name == selected.activity }
                    require(type != null && !type.isCalibration) { "Wake activity unavailable" }
                    Prefs.restoreWakeSnapshot(selected.options)
                    ActivityHost.setCurrentActivity(type)
                    selected.pattern?.let { (ActivityHost.currentActivity.value.instance as? MillionActivity)?.setPatternNumber(it) }
                    ActivityHost
                }
                "generator" -> {
                    require(selected.channels.size == 2)
                    val shapes = selected.channels.map { value ->
                        requireNotNull(generatorWaveShapes.find { it.name == value.amp }) to
                            requireNotNull(generatorWaveShapes.find { it.name == value.freq })
                    }
                    Prefs.restoreWakeSnapshot(selected.options)
                    selected.channels.forEachIndexed { index, value ->
                        val channel = Generator.getChannel(index)
                        channel.setAmpWave(shapes[index].first)
                        channel.setFreqWave(shapes[index].second)
                        channel.setMinAmp(value.minAmp); channel.setMaxAmp(value.maxAmp)
                        channel.setMinFreq(value.minFreq); channel.setMaxFreq(value.maxFreq); channel.setSpeed(value.speed)
                    }
                    Generator.updateInfo()
                    Generator
                }
                else -> error("Wake selection unavailable")
            }
            MainOptions.setChannelPower(0, saved.powerA); MainOptions.setChannelPower(1, saved.powerB)
            ModeRates.preference(selected.mode).value = RatePolicy.valid(selected.speed)
            if (selected.mode == "file") Player.registerFile(target, selected.uri)
            Player.switchPulseSource(target)
            envelope.begin()
            try { Player.startPlayer(from = 0.0) } catch (failure: Exception) { Player.stopPlayer(); throw failure }
            check(Player.playerState.value.isPlaying) { "Playback could not start" }
            report("Wake started")
        } catch (failure: Exception) {
            report("Wake skipped: ${failure.message ?: "unavailable"}")
        } finally {
            executing = false
            val previous = executingUri
            executingUri = null
            releaseUnused(previous)
        }
    }
}

class WakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WakeStartService.acquireLease(context)
        runCatching { ContextCompat.startForegroundService(context, Intent(context, WakeStartService::class.java)) }
            .onFailure { WakeStartService.releaseLease(); WakeTimer.cancel(); HLog.w("Wake", "Scheduled playback service unavailable") }
    }
}

/** Exact-alarm entry owns a visible, bounded preparation service, not a long broadcast. */
class WakeStartService : Service() {
    companion object {
        private var lease: PowerManager.WakeLock? = null
        @Synchronized fun acquireLease(context: Context) {
            if (lease?.isHeld == true) return
            lease = context.getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "${context.packageName}:wake-start").apply {
                    setReferenceCounted(false)
                    acquire(35_000L)
                }
        }
        @Synchronized fun releaseLease() { lease?.let { if (it.isHeld) it.release() }; lease = null }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        acquireLease(this)
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("wake_start", "Wake preparation", NotificationManager.IMPORTANCE_LOW))
        val notification = NotificationCompat.Builder(this, "wake_start").setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Wake timer").setContentText("Preparing scheduled playback").build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(43, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(43, notification)
        if (job == null) job = scope.launch {
            try {
                withTimeout(20_000) { WakeTimer.fire() }
                // Keep a screen-off start awake through its bounded initial ramp.
                withTimeoutOrNull(11_000) {
                    while (WakeTimer.envelope.active && Player.playerState.value.isPlaying) delay(100)
                }
            } finally { releaseLease(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() { scope.cancel(); releaseLease(); super.onDestroy() }
}
