package com.example.howl

import android.content.Context
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import java.io.File

class NextBuildBehaviorTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    @Before fun setup() {
        val deadline = System.currentTimeMillis() + 10000
        while (!HowlApp.runtimeReady && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertTrue(HowlApp.runtimeReady)
        assertTrue(android.os.Build.MODEL.contains("sdk_gwear"))
        main { assertTrue(OutputManager.outputs.value.isEmpty()); Player.stopPlayer(); TimerAcknowledgment.set(true) }
    }
    @After fun cleanup() { main {
        Player.stopPlayer(); Player.switchPulseSource(null); SleepTimer.set(0); WakeTimer.cancel(); TimerAcknowledgment.set(true)
        for (mode in listOf("file", "activity", "generator")) ModeRates.set(mode, 1f)
        PhonePrivacy.set(PhonePrivacyMode.ALWAYS)
    } }
    @Test fun inactiveRatesDoNotSwitchOrStartAndLiveChangesKeepPosition() = main {
        Player.switchPulseSource(Generator); Player.playhead.seek(12.0)
        ModeRates.set("activity", 2f); ModeRates.set("file", .5f)
        assertSame(Generator, Player.playerState.value.activePulseSource)
        assertFalse(Player.playerState.value.isPlaying)
        assertEquals(12.0, Player.getCurrentPosition(), .001)
        assertEquals(1f, Prefs.generatorPlaybackSpeed.value, 0f)
        ModeRates.set("generator", 4f)
        assertEquals(12.0, Player.getCurrentPosition(), .001)
        assertEquals(1.0, Player.playhead.speed, 0.0)
        ActivityHost.setCurrentActivity(ActivityType.LICKS)
        Player.switchPulseSource(ActivityHost); Player.playhead.seek(8.0)
        ModeRates.set("activity", .25f)
        assertEquals(8.0, Player.getCurrentPosition(), .001)
        assertEquals(.25, Player.playhead.speed, 0.0)
        assertFalse(Player.playerState.value.isPlaying)
    }
    @Test fun unacknowledgedTimersAreRejectedFromPhoneAndWatchHostAndUpgradeCancelsBoth() = main {
        TimerAcknowledgment.set(false)
        try { SleepTimer.set(1); fail("Unacknowledged Sleep accepted") } catch (_: IllegalStateException) { }
        try { HowlControlHost.wakeTimer(true, 7, 0, "generator", 0, 0); fail("Unacknowledged Wake accepted") } catch (_: IllegalStateException) { }
        TimerAcknowledgment.set(true)
        SleepTimer.set(2); WakeTimer.arm(7, 0, "generator", 0, 0)
        context.getSharedPreferences("timer_acknowledgment", Context.MODE_PRIVATE).edit().putString("version", "older-wording").commit()
        TimerAcknowledgment.initialize()
        assertFalse(TimerAcknowledgment.accepted()); assertNull(SleepTimer.deadlineMillis()); assertNull(WakeTimer.plan())
        assertFalse(Player.playerState.value.isPlaying)
    }
    @Test fun wakeFreezesEachModesOwnRateAndBaseSpeeds() = main {
        ActivityHost.setCurrentActivity(ActivityType.LICKS)
        ModeRates.set("activity", .5f); ModeRates.set("generator", 4f)
        assertEquals(.5f, WakeTimer.selection("activity").speed, 0f)
        val selected = WakeTimer.selection("generator")
        assertEquals(4f, selected.speed, 0f)
        assertEquals(Generator.channelA.getInfo().speed, selected.channels.first().speed, 0.0)
        ModeRates.set("generator", .25f)
        assertEquals(4f, selected.speed, 0f)
    }
    @Test fun remoteFileUsesExternalClockAndCannotChangeItsLocalRate() = main {
        val source = FunscriptPulseSource().apply { loadFromString("""{"actions":[{"at":0,"pos":0},{"at":1000,"pos":100}]}""", "Remote") }
        Player.switchPulseSource(source); Prefs.playerPlaybackSpeed.value = 4f; Player.refreshRate()
        assertEquals(1.0, Player.playhead.speed, 0.0)
        assertFalse(ModeRates.editable("file"))
        try { ModeRates.set("file", 2f); fail("External clock overridden") } catch (_: IllegalArgumentException) { }
        Player.switchPulseSource(Generator)
    }
    @Test fun modeRatesDoNotMoveTheSleepDeadlineOrPowerTargets() = main {
        SleepTimer.set(2)
        val deadline = SleepTimer.deadlineMillis()
        val power = MainOptions.state.value.channelAPower
        ModeRates.set("generator", 4f); ModeRates.set("activity", .25f); ModeRates.set("file", 2f)
        assertEquals(deadline, SleepTimer.deadlineMillis())
        assertEquals(power, MainOptions.state.value.channelAPower)
        val left = SleepTimer.status().remainingSeconds!!
        assertTrue(left in 118..120)
    }
    @Test fun clearedPausedFileDoesNotReappearButPlayingFileHasCurrentEntry() = main {
        RecentFiles.clear()
        val source = FunscriptPulseSource().apply { loadFromString("""{"actions":[{"at":0,"pos":0},{"at":60000,"pos":100}]}""", "Current fixture") }
        Player.registerFile(source,"file:///current-fixture.funscript")
        Player.switchPulseSource(source)
        assertTrue(HowlControlHost.catalog("files", 0).items.isEmpty())
        Player.startPlayer()
        assertEquals(HowlControlHost.status().currentFileId, HowlControlHost.catalog("files", 0).items.single().id)
        assertEquals(HowlControlHost.status().currentFileId,HowlControlHost.status().selectedFileId)
        Player.selectPreparedFile("file:///prepared-fixture.funscript")
        assertNull(HowlControlHost.status().selectedFileId)
        HowlControlHost.loadRecent(HowlControlHost.status().currentFileId!!)
        assertEquals(HowlControlHost.status().currentFileId,HowlControlHost.status().selectedFileId)
        assertTrue(Player.playerState.value.isPlaying)
        Player.stopPlayer()
        assertTrue(HowlControlHost.catalog("files", 0).items.isEmpty())
    }
    @Test fun longPowerIntervalsKeepExistingLimitsAndDoNotStartPlayback() = main {
        for (minutes in longerAutoIncreaseMinutes) setAutoIncreaseInterval(0, minutes * 60)
        assertEquals(3600, Prefs.powerAutoIncrementDelayA.value)
        assertFalse(Player.playerState.value.isPlaying)
        setAutoIncreaseInterval(0, 120)
    }
}
