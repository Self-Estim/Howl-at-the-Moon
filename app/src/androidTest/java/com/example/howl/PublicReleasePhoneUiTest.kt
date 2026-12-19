package com.example.howl

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.howl.ui.theme.AppTheme
import org.junit.*
import org.junit.Assert.*

class PublicReleasePhoneUiTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun setup() {
        assertTrue("Disposable emulator required", android.os.Build.MODEL.contains("sdk_gwear"))
        val deadline=System.currentTimeMillis()+10000
        while(!HowlApp.runtimeReady && System.currentTimeMillis()<deadline) Thread.sleep(50)
        assertTrue(HowlApp.runtimeReady)
        compose.runOnIdle {
            Player.stopPlayer(); WakeTimer.cancel(); SleepTimer.set(0)
            context.getSharedPreferences("wake_timer",Context.MODE_PRIVATE).edit().clear().commit()
            TimerAcknowledgment.set(true); PhonePrivacy.set(PhonePrivacyMode.ALWAYS)
            MainOptions.setGlobalMute(false); MainOptions.setAutoIncreasePower(false)
            MainOptions.zeroPower(); Prefs.powerLimitA.value=70; Prefs.powerLimitB.value=70
            Prefs.powerStepA.value=1; Prefs.powerStepB.value=1
            Prefs.powerAutoIncrementDelayA.value=120; Prefs.powerAutoIncrementDelayB.value=120
            PowerLinks.manual(true); PowerLinks.automatic(true)
        }
    }
    @After fun cleanup() { compose.runOnIdle {
        WakeTimer.cancel(); SleepTimer.set(0); Player.stopPlayer(); MainOptions.setGlobalMute(false)
        MainOptions.setAutoIncreasePower(false); MainOptions.zeroPower()
        Prefs.powerLimitA.value=70; Prefs.powerLimitB.value=70
        Prefs.powerAutoIncrementDelayA.value=120; Prefs.powerAutoIncrementDelayB.value=120
        PowerLinks.manual(true); PowerLinks.automatic(true)
        context.getSharedPreferences("wake_timer",Context.MODE_PRIVATE).edit().clear().commit()
    } }
    @Test fun removedExperimentsAreNotOfferedEvenWithALegacySmoothChoice() {
        compose.runOnIdle {
            Prefs.restoreWakeSnapshot(mapOf("activity_waveform_mode" to "ENHANCED"))
            ActivityHost.setCurrentActivity(ActivityType.SIMPLEX)
            assertTrue(ActivityType.entries.none { it.name.contains("cowboy",true) || it.displayName.contains("cowboy",true) })
        }
        val model=ActivityHostViewModel()
        compose.setContent { AppTheme { ActivityHostPanel(model) } }
        compose.onNodeWithText("Waveform method").assertDoesNotExist()
        compose.onNodeWithText("Smooth").assertDoesNotExist()
        compose.onNodeWithText("Cowboy").assertDoesNotExist()
    }
    @Test fun wakeActivityPickerDoesNotChangeOrdinarySelectionAndArmingFreezesItsChoice() {
        compose.runOnIdle { ActivityHost.setCurrentActivity(ActivityType.LICKS) }
        compose.setContent { AppTheme { WakeTimerDialog({}) } }
        compose.onNodeWithText("Choose Wake activity").performScrollTo().performClick()
        compose.onNodeWithText("Simplex").performScrollTo().performClick()
        compose.onNodeWithText("Activity: Simplex").assertExists()
        compose.runOnIdle {
            assertEquals(ActivityType.LICKS,ActivityHost.currentActivity.value.type)
            assertEquals(ActivityType.SIMPLEX,WakeTimer.selectedActivity())
            assertFalse(Player.playerState.value.isPlaying)
            WakeTimer.arm(7,0,"activity",0,0)
            WakeTimer.selectActivity(ActivityType.CHAOS)
            assertEquals("SIMPLEX",WakeTimer.plan()!!.selection.activity)
        }
    }
    @Test fun manualLinkIsAboveSwapAndAffectsBothPowersWithoutStartingPlayback() {
        val model=MainOptionsViewModel()
        compose.runOnIdle { MainOptions.setChannelPower(0,20); MainOptions.setChannelPower(1,30) }
        compose.setContent { AppTheme { MainOptionsPanel(model) } }
        val link=compose.onNodeWithContentDescription("Unlink power channels").assertIsDisplayed()
        val swap=compose.onNodeWithContentDescription("Swap channels").fetchSemanticsNode().boundsInRoot
        assertTrue(link.fetchSemanticsNode().boundsInRoot.top<swap.top)
        for (channel in listOf("A", "B")) assertEquals(
            compose.onNodeWithTag("power-value-$channel").fetchSemanticsNode().boundsInRoot.center.y,
            link.fetchSemanticsNode().boundsInRoot.center.y, 1f)
        assertEquals(swap.center.x,link.fetchSemanticsNode().boundsInRoot.center.x,1f)
        link.performClick()
        compose.runOnIdle { assertEquals(20 to 30,MainOptions.getPowerLevels()); model.incrementChannelPower(0); assertEquals(21 to 30,MainOptions.getPowerLevels()) }
        compose.onNodeWithContentDescription("Link power channels").performClick()
        compose.runOnIdle { model.incrementChannelPower(1); assertEquals(22 to 31,MainOptions.getPowerLevels()); assertFalse(Player.playerState.value.isPlaying) }
    }
    @Test fun powerLinkStaysCenteredWithMixedDigitsAndLargerText() {
        val model=MainOptionsViewModel()
        compose.runOnIdle {
            Prefs.powerLimitA.value=200; Prefs.powerLimitB.value=200
            MainOptions.setChannelPower(0,7); MainOptions.setChannelPower(1,120)
        }
        compose.setContent {
            val density=androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides
                androidx.compose.ui.unit.Density(density.density,1.3f)) {
                AppTheme { MainOptionsPanel(model) }
            }
        }
        val link=compose.onNodeWithContentDescription("Unlink power channels").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        for(channel in listOf("A","B")) assertEquals(
            compose.onNodeWithTag("power-value-$channel").fetchSemanticsNode().boundsInRoot.center.y,link.center.y,1f)
        assertTrue(link.height/compose.density.density>=48f)
    }
    @Test fun automaticLinkSharesCadenceAndRemainsSeparateFromManualLinkAndActivation() {
        compose.runOnIdle {
            MainOptions.setChannelPower(0,20); MainOptions.setChannelPower(1,30)
            setAutoIncreaseInterval(0,5)
            assertEquals(5,Prefs.powerAutoIncrementDelayB.value)
            assertFalse(MainOptions.state.value.autoIncreasePower)
            MainOptions.setAutoIncreasePower(true); MainOptions.autoIncreasePower(5.0)
            assertEquals(21 to 31,MainOptions.getPowerLevels())
            PowerLinks.automatic(false); setAutoIncreaseInterval(1,10)
            MainOptions.autoIncreasePower(5.0)
            assertEquals(22 to 31,MainOptions.getPowerLevels())
            assertTrue(Prefs.powerChannelsLinked.value)
            PowerLinks.automatic(true)
            assertEquals(22 to 31,MainOptions.getPowerLevels())
            assertEquals(5,Prefs.powerAutoIncrementDelayB.value)
            assertFalse(Player.playerState.value.isPlaying)
        }
    }
    @Test fun phoneAndWatchHostShareConfirmedLinkChoices() {
        val model=MainOptionsViewModel()
        compose.setContent { AppTheme { MainOptionsPanel(model) } }
        compose.runOnIdle { HowlControlHost.powerLink(false); HowlControlHost.autoIncreaseLink(false) }
        compose.onNodeWithContentDescription("Link power channels").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(false,HowlControlHost.status().powerLinked)
            assertEquals(false,HowlControlHost.status().autoIncreaseLinked)
            PowerLinks.manual(true)
            assertEquals(true,HowlControlHost.status().powerLinked)
        }
    }
    @Test fun discreetWakeActivityPickerUsesNeutralLabels() {
        compose.runOnIdle { PhonePrivacy.set(PhonePrivacyMode.DISCREET) }
        compose.setContent { AppTheme { WakeTimerDialog({}) } }
        compose.onNodeWithText("Choose Wake activity").performScrollTo().performClick()
        compose.onNodeWithText("Simplex").assertDoesNotExist()
        compose.onNodeWithText(PhonePrivacy.activityLabel(ActivityType.SIMPLEX,false)).performScrollTo().assertIsDisplayed()
    }

}
