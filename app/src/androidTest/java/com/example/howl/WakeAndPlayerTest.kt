package com.example.howl

import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

/** Uses only a memory recorder on a disposable emulator; never a physical output. */
@RunWith(AndroidJUnit4::class)
class WakeAndPlayerTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val context get()=instrumentation.targetContext
    private val store get()=context.getSharedPreferences("wake_timer",Context.MODE_PRIVATE)
    private fun main(block:()->Unit)=instrumentation.runOnMainSync(block)
    private lateinit var file:File
    @Before fun setup() {
        val deadline=System.currentTimeMillis()+10_000
        while(!HowlApp.runtimeReady && System.currentTimeMillis()<deadline) Thread.sleep(50)
        assertTrue(HowlApp.runtimeReady)
        assertTrue("Tests require an emulator", android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("sdk_gwear"))
        file=File(context.cacheDir,"wake-fixture.funscript")
        file.writeText("""{"version":"1.0","actions":[{"at":0,"pos":0},{"at":60000,"pos":100}]}""")
        main {
            assertTrue(OutputManager.outputs.value.isEmpty())
            TimerAcknowledgment.set(true)
            WakeTimer.cancel(); SleepTimer.set(0); Player.stopPlayer()
            MainOptions.setGlobalMute(false); MainOptions.zeroPower(); Prefs.playerPlaybackSpeed.value=1f
        }
    }
    @After fun cleanup() {
        main {
            WakeTimer.cancel(); SleepTimer.set(0); Player.stopPlayer(); MainOptions.setGlobalMute(false)
            OutputManager.restoreOutputs(emptyList()); RecentFiles.clear(); MainOptions.zeroPower()
            Prefs.powerGentleStart.value=true; Prefs.playerPlaybackSpeed.value=1f
            store.edit().clear().commit()
        }
        file.delete()
    }
    private fun saveDue(selection:WakeSelection, delay:Long=0, boot:Int=Settings.Global.getInt(context.contentResolver,Settings.Global.BOOT_COUNT)) {
        store.edit().putString("armed",Json.encodeToString(WakePlan("test",System.currentTimeMillis()+delay,boot,selection,10,15))).commit()
    }
    private fun fire()=runBlocking { withContext(Dispatchers.Main) { WakeTimer.fire() } }
    @Test fun preparingAnotherFileLeavesCurrentPlaybackAndSelectionAloneUntilPlaySelected() {
        val model=PlayerViewModel()
        main { Player.switchPulseSource(Generator); Player.startPlayer(); model.prepareFile(Uri.fromFile(file),context) }
        val deadline=System.currentTimeMillis()+10_000
        while(model.prepared.value==null && System.currentTimeMillis()<deadline) Thread.sleep(50)
        assertNotNull(model.prepared.value)
        main {
            assertSame(Generator,Player.playerState.value.activePulseSource); assertTrue(Player.playerState.value.isPlaying)
            model.playPrepared(context)
            assertTrue(Player.playerState.value.activePulseSource is FunscriptPulseSource)
            assertTrue(Player.playerState.value.isPlaying); assertTrue(Player.getCurrentPosition()<1.0)
            assertEquals(1,Player.filePlays.value)
        }
    }
    @Test fun failedPreparationDoesNotStopOrReplaceCurrentPlayback() {
        main { Player.switchPulseSource(Generator); Player.startPlayer() }
        val missing=Player.prepareFile(Uri.fromFile(File(context.cacheDir,"absent.hwl")),context)
        assertNull(missing)
        main { assertSame(Generator,Player.playerState.value.activePulseSource); assertTrue(Player.playerState.value.isPlaying) }
    }
    @Test fun playsIncludeFirstStartAndRepeatButNotPauseAndResetAfterOtherPlayback() {
        main {
            assertTrue(Player.loadFile(Uri.fromFile(file),context)); val source=Player.playerState.value.activePulseSource
            assertEquals(0,Player.filePlays.value)
            Player.startPlayer(); assertEquals(1,Player.filePlays.value)
            Player.noteFileRepeat(); assertEquals(2,Player.filePlays.value)
            Player.stopPlayer(); Player.startPlayer(); assertEquals(2,Player.filePlays.value)
            Player.stopPlayer(); assertTrue(Player.loadFile(Uri.fromFile(file),context))
            assertEquals("A new unplayed file starts at zero",0,Player.filePlays.value)
            Player.switchPulseSource(source); Player.startPlayer(); assertEquals(2,Player.filePlays.value)
            Player.stopPlayer(); Player.switchPulseSource(Generator); Player.startPlayer(); assertEquals(0,Player.filePlays.value)
            Player.stopPlayer(); Player.switchPulseSource(source); Player.startPlayer(); assertEquals(1,Player.filePlays.value)
        }
    }
    @Test fun wakeFileStartsAtBeginningWithSavedPowersAndIndependentRampExactlyOnce() {
        main {
            OutputManager.restoreOutputs(listOf(OutputState("RECORDER")))
            Player.loadFile(Uri.fromFile(file),context); Player.seek(40.0)
            Prefs.powerGentleStart.value=false
            saveDue(WakeSelection("file","Fixture",uri=Uri.fromFile(file).toString()))
        }
        fire()
        main {
            assertTrue(WakeTimer.lastResult,Player.playerState.value.isPlaying)
            assertTrue(Player.getCurrentPosition()<2.0)
            assertEquals(10,MainOptions.state.value.channelAPower); assertEquals(15,MainOptions.state.value.channelBPower)
            assertTrue(WakeTimer.envelope.active); assertTrue(WakeTimer.envelope.gain()<.2f)
            assertNull(WakeTimer.plan()); Player.stopPlayer()
        }
        fire(); main { assertFalse(Player.playerState.value.isPlaying) }
    }
    @Test fun exactAlarmEntersBoundedServiceAndStartsSavedFile() {
        main {
            OutputManager.restoreOutputs(listOf(OutputState("RECORDER")))
            saveDue(WakeSelection("file","Fixture",uri=Uri.fromFile(file).toString()))
            val intent=android.content.Intent(context,WakeReceiver::class.java)
            val pending=android.app.PendingIntent.getBroadcast(context,41,intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            context.getSystemService(android.app.AlarmManager::class.java).setExactAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+1_000,pending)
        }
        val deadline=System.currentTimeMillis()+15_000
        while(!WakeTimer.lastResult.contains("started") && System.currentTimeMillis()<deadline) Thread.sleep(50)
        main {
            assertEquals("Wake started",WakeTimer.lastResult)
            assertTrue(Player.playerState.value.isPlaying); assertNull(WakeTimer.plan())
        }
    }
    @Test fun unavailableOutputConsumesWakeAndDoesNotReplayAfterOutputReturns() {
        main { saveDue(WakeSelection("generator","Generator")) }; fire()
        main { assertFalse(Player.playerState.value.isPlaying); assertNull(WakeTimer.plan()); OutputManager.restoreOutputs(listOf(OutputState("RECORDER"))) }
        fire(); main { assertFalse(Player.playerState.value.isPlaying) }
    }
    @Test fun playingOrMutedStateWinsOverWakeWithoutChangingPowers() {
        main {
            OutputManager.restoreOutputs(listOf(OutputState("RECORDER")))
            Player.switchPulseSource(Generator); Player.startPlayer(); saveDue(WakeSelection("activity","Activity"))
        }
        fire(); main {
            assertSame(Generator,Player.playerState.value.activePulseSource); assertTrue(Player.playerState.value.isPlaying)
            Player.stopPlayer(); MainOptions.setGlobalMute(true); saveDue(WakeSelection("generator","Generator"))
        }
        fire(); main { assertFalse(Player.playerState.value.isPlaying); assertEquals(0,MainOptions.state.value.channelAPower) }
    }
    @Test fun wakeRestoresFrozenGeneratorAndActivitySettings() {
        lateinit var generator:WakeSelection
        main {
            OutputManager.restoreOutputs(listOf(OutputState("RECORDER")))
            Prefs.generatorAutoChange.value=false
            generator=WakeTimer.selection("generator")
            Generator.randomise(); saveDue(generator)
        }
        fire()
        main {
            assertTrue(WakeTimer.lastResult,Player.playerState.value.isPlaying)
            assertSame(Generator,Player.playerState.value.activePulseSource)
            val expected=generator.channels.first(); val actual=Generator.channelA.getInfo()
            assertEquals(expected.amp,actual.ampWaveName); assertEquals(expected.speed,actual.speed,.00001)
            assertEquals(expected.minAmp,actual.minAmp,.00001); assertEquals(expected.maxAmp,actual.maxAmp,.00001)
            Player.stopPlayer()
            ActivityHost.setCurrentActivity(ActivityType.entries.first { !it.isCalibration })
            Prefs.activityChangeProbability.value=0f
            val activity=WakeTimer.selection("activity")
            ActivityHost.setCurrentActivity(ActivityType.entries.last { !it.isCalibration })
            saveDue(activity)
        }
        fire()
        main {
            assertTrue(WakeTimer.lastResult,Player.playerState.value.isPlaying)
            assertSame(ActivityHost,Player.playerState.value.activePulseSource)
            assertEquals(ActivityType.entries.first { !it.isCalibration },ActivityHost.currentActivity.value.type)
        }
    }
    @Test fun rebootAndMissedStartDiscardSavedSchedule() {
        main {
            saveDue(WakeSelection("generator","Generator"),boot=-99); assertNull(WakeTimer.plan())
            assertTrue(WakeTimer.lastResult.contains("restart"))
            saveDue(WakeSelection("generator","Generator"),delay=-31_000); assertNull(WakeTimer.plan())
            assertTrue(WakeTimer.lastResult.contains("missed"))
        }
        fire(); main { assertFalse(Player.playerState.value.isPlaying) }
    }
    @Test fun armFreezesActivityAndPowersAndCanCancelWithoutPlaying() {
        main {
            val type=ActivityType.entries.first { !it.isCalibration }
            ActivityHost.setCurrentActivity(type); MainOptions.setChannelPower(0,20)
            WakeTimer.arm(7,15,"activity",20,25,false)
            val saved=requireNotNull(WakeTimer.plan())
            ActivityHost.setCurrentActivity(ActivityType.entries.last { !it.isCalibration }); MainOptions.setChannelPower(0,1)
            assertEquals(type.name,saved.selection.activity); assertEquals(20,WakeTimer.plan()?.powerA)
            assertFalse(Player.playerState.value.isPlaying); WakeTimer.cancel(); assertNull(WakeTimer.plan())
            val options=WakeTimer.settings()
            assertTrue(options.configured); assertFalse(options.useCurrentPowers)
            assertEquals(7,options.hour); assertEquals(15,options.minute); assertEquals(20,options.powerA)
        }
    }
}
