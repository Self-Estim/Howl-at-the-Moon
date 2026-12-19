package com.example.howl

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.howl.ui.theme.AppTheme
import dev.control.contract.DisplayMode
import org.junit.*
import org.junit.Assert.*

class SharedPrivacyUiTest {
    @get:Rule val compose = createComposeRule()
    @Before fun setup() {
        compose.waitUntil(10000) { HowlApp.runtimeReady }
        compose.runOnIdle {
            assertTrue(OutputManager.outputs.value.isEmpty())
            Player.stopPlayer(); TimerAcknowledgment.set(true); SleepTimer.set(0); WakeTimer.cancel()
            WatchDisplay.foreground(); PhonePrivacy.set(PhonePrivacyMode.DISCREET)
        }
    }
    @After fun cleanup() { compose.runOnIdle {
        Player.stopPlayer(); SleepTimer.set(0); WakeTimer.cancel(); TimerAcknowledgment.set(true)
        WatchDisplay.close(); PhonePrivacy.set(PhonePrivacyMode.DISCREET)
    } }
    @Test fun allPhoneShortcutsAndWatchHostUseOneMode() {
        compose.setContent { AppTheme { Column { PhonePrivacyButton(); PhonePrivacyButton() } } }
        compose.onAllNodesWithContentDescription("Phone names hidden. Show names temporarily").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("Phone names hidden. Show names temporarily")[0].performClick()
        compose.onAllNodesWithContentDescription("Phone names temporarily shown. Always show names").assertCountEquals(2)
        compose.runOnIdle {
            assertEquals(DisplayMode.TEMPORARY, HowlControlHost.status().display!!.mode)
            HowlControlHost.setDisplay(DisplayMode.ALWAYS)
        }
        compose.onAllNodesWithContentDescription("Phone names always shown. Hide names").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("Phone names always shown. Hide names")[1].performClick()
        compose.runOnIdle { assertEquals(DisplayMode.DISCREET, HowlControlHost.status().display!!.mode) }
        compose.onAllNodesWithContentDescription("Phone names hidden. Show names temporarily").assertCountEquals(2)
    }
    @Test fun watchTemporaryExpiryHidesPhoneAndAlwaysSurvivesContextClose() {
        compose.setContent { AppTheme { PhonePrivacyButton() } }
        compose.runOnIdle {
            WatchDisplay.view("watch-player", 1); HowlControlHost.setDisplay(DisplayMode.TEMPORARY)
            assertTrue(PhonePrivacy.namesVisible())
        }
        compose.onNodeWithContentDescription("Phone names temporarily shown. Always show names").assertIsDisplayed()
        compose.runOnIdle { WatchDisplay.view("watch-activity", 3) }
        compose.onNodeWithContentDescription("Phone names hidden. Show names temporarily").assertIsDisplayed()
        compose.runOnIdle { HowlControlHost.setDisplay(DisplayMode.ALWAYS); WatchDisplay.close(); PhonePrivacy.background() }
        compose.onNodeWithContentDescription("Phone names always shown. Hide names").assertIsDisplayed()
    }
    @Test fun closeIsVisibleAndPreservesArmedWakeAndRunningSleep() {
        val model = MainOptionsViewModel()
        compose.runOnIdle { SleepTimer.set(10); WakeTimer.arm(7, 0, "generator", 0, 0) }
        val wake = WakeTimer.plan()
        val sleep = SleepTimer.deadlineMillis()
        compose.setContent { AppTheme { MainOptionsPanel(model) } }
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithContentDescription("Phone names hidden. Show names temporarily").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Wake hour").performScrollTo().performClick().performTextReplacement("08")
        compose.onNodeWithContentDescription("Close Sleep/Wake").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(wake, WakeTimer.plan()); assertEquals(sleep, SleepTimer.deadlineMillis()) }
        compose.onNodeWithContentDescription("Sleep timer").performClick()
        compose.onNodeWithContentDescription("Close Sleep/Wake").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(wake, WakeTimer.plan()); assertEquals(sleep, SleepTimer.deadlineMillis()) }
    }
    @Test fun oldActualRevisionIsUncheckedAndCannotBeAcceptedFromOldWatch() {
        compose.runOnIdle {
            SleepTimer.set(10); WakeTimer.arm(7, 0, "generator", 0, 0)
            InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("timer_acknowledgment", Context.MODE_PRIVATE).edit()
                .putString("version", "sleep-wake-injury-1").commit()
            TimerAcknowledgment.initialize()
            assertFalse(TimerAcknowledgment.accepted()); assertNull(WakeTimer.plan()); assertNull(SleepTimer.deadlineMillis())
            assertFalse(HowlControlHost.status().timerAcknowledgment!!.accepted)
            try { HowlControlHost.acknowledgeTimers("sleep-wake-injury-1", true); fail("Old wording accepted") }
            catch (_: IllegalArgumentException) { }
        }
        val model = MainOptionsViewModel()
        compose.setContent { AppTheme { MainOptionsPanel(model) } }
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithContentDescription("Accept Sleep/Wake risks").assertIsOff()
        compose.onNodeWithContentDescription("Accept Sleep/Wake risks").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Close Sleep/Wake").performClick()
        compose.runOnIdle { TimerAcknowledgment.initialize(); assertTrue(TimerAcknowledgment.accepted()) }
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithContentDescription("Accept Sleep/Wake risks").assertIsOn()
        compose.onNodeWithContentDescription("Close Sleep/Wake").performClick()
    }
}
