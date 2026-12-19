package com.example.howl

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Run alone in a fresh instrumented process, before the normal phone suite initializes Sleep. */
class WakeSleepRecoveryTest {
    @Test fun expiredSavedSleepDoesNotBlockAColdWake() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val context=instrumentation.targetContext
        val readyBy=System.currentTimeMillis()+10_000
        while(!HowlApp.runtimeReady && System.currentTimeMillis()<readyBy) Thread.sleep(50)
        assertTrue(HowlApp.runtimeReady)
        assertTrue("Disposable emulator only",android.os.Build.MODEL.contains("sdk_gwear"))
        assertTrue(OutputManager.outputs.value.isEmpty())
        val boot=Settings.Global.getInt(context.contentResolver,Settings.Global.BOOT_COUNT)
        val expired=SystemClock.elapsedRealtime()-1_000
        context.getSharedPreferences("controller_local",Context.MODE_PRIVATE).edit()
            .putInt("minutes",1).putInt("boot",boot).putLong("deadline",expired).commit()
        val file=File(context.cacheDir,"cold-wake.funscript")
        file.writeText("""{"version":"1.0","actions":[{"at":0,"pos":0},{"at":60000,"pos":100}]}""")
        val store=context.getSharedPreferences("wake_timer",Context.MODE_PRIVATE)
        try {
            instrumentation.runOnMainSync {
                assertEquals("Run this test alone before Sleep has initialized",expired,SleepTimer.deadlineMillis())
                MainOptions.setGlobalMute(false)
                OutputManager.restoreOutputs(listOf(OutputState("RECORDER")))
                store.edit().putString("armed",Json.encodeToString(WakePlan("cold",System.currentTimeMillis(),boot,
                    WakeSelection("file","Fixture",uri=Uri.fromFile(file).toString()),5,7))).commit()
            }
            runBlocking { withContext(Dispatchers.Main) { WakeTimer.fire() } }
            instrumentation.runOnMainSync {
                assertEquals("Wake started",WakeTimer.lastResult)
                assertTrue(Player.playerState.value.isPlaying)
                assertNull(SleepTimer.deadlineMillis()); assertNull(WakeTimer.plan())
                assertEquals(5,MainOptions.state.value.channelAPower)
                assertEquals(7,MainOptions.state.value.channelBPower)
            }
        } finally {
            instrumentation.runOnMainSync {
                Player.stopPlayer(); SleepTimer.set(0); WakeTimer.cancel()
                OutputManager.restoreOutputs(emptyList()); MainOptions.zeroPower()
                store.edit().clear().commit()
            }
            file.delete()
        }
    }
}
