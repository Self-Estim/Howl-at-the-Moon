package com.example.howl

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.howl.ui.theme.AppTheme
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Render on the isolated emulator configured with a rectangular phone-sized display. */
class PhoneTimerUiTest {
    @get:Rule val compose = createComposeRule()
    @Before fun setup() {
        compose.runOnIdle { TimerAcknowledgment.set(true); PhonePrivacy.set(PhonePrivacyMode.ALWAYS); SleepTimer.set(0); WakeTimer.cancel(); Player.stopPlayer() }
        val model = MainOptionsViewModel()
        compose.setContent { AppTheme { MainOptionsPanel(model) } }
        compose.waitUntil(10_000) {
            runCatching {
                compose.onAllNodesWithContentDescription("Sleep timer").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
    }
    @Test fun timerUsesTheSharedToolbarWithoutASeparateTextRow() {
        compose.onNodeWithText("Sleep timer").assertDoesNotExist()
        for (label in listOf("Mute output", "Auto increase power", "Pulse chart", "Swap channels", "Sleep timer")) {
            val bounds = compose.onNodeWithContentDescription(label).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val scale = compose.density.density
            assertTrue("$label touch width", bounds.width / scale >= 48f)
            assertTrue("$label touch height", bounds.height / scale >= 48f)
        }
    }
    @Test fun iconOpensTheTimerDialogAndPresetDoesNotStartIt() {
        compose.onNodeWithContentDescription("Sleep timer").performClick()
        compose.onNodeWithText("Stop in:").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("15 min").performScrollTo().performClick()
        compose.runOnIdle { assertNull(SleepTimer.deadlineMillis()); assertFalse(Player.playerState.value.isPlaying) }
        compose.onNodeWithText("Start timer").performScrollTo().performClick()
        compose.runOnIdle { assertNotNull(SleepTimer.deadlineMillis()); SleepTimer.set(0) }
    }
    @Test fun explanationPrecedesStopInAndMinutesFollowItImmediately() {
        compose.onNodeWithContentDescription("Sleep timer").performClick()
        val explanation = compose.onNodeWithText("Fades output over", substring = true).performScrollTo().fetchSemanticsNode().positionInRoot.y
        val label = compose.onNodeWithText("Stop in:").fetchSemanticsNode().positionInRoot.y
        val preset = compose.onNodeWithText("15 min").fetchSemanticsNode().positionInRoot.y
        assertTrue(explanation < label)
        assertTrue(label < preset)
    }
    @Test fun wakeDialogShowsRestartNoticeAndItsOwnPlayerPicker() {
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithText(WakeTimer.RESTART_NOTICE).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Player",useUnmergedTree=true).performScrollTo().performClick()
        compose.onNodeWithText("Choose Wake file").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertFalse(Player.playerState.value.isPlaying) }
        screenshot("v9-phone-wake-file.png")
    }
    @Test fun wakeArmingShowsSavedSummaryWithoutStartingPlayback() {
        compose.runOnIdle { ActivityHost.setCurrentActivity(ActivityType.entries.first { !it.isCalibration }) }
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithText("Arm Wake").performClick()
        compose.runOnIdle { assertNotNull(WakeTimer.plan()); assertFalse(Player.playerState.value.isPlaying) }
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithText("Armed ",substring=true).performScrollTo().assertIsDisplayed()
        screenshot("v9-phone-wake.png")
        compose.onNodeWithText("Cancel Wake").performClick()
        compose.runOnIdle { assertNull(WakeTimer.plan()) }
    }
    private fun screenshot(name:String) {
        compose.waitForIdle()
        val instrumentation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val bitmap=instrumentation.uiAutomation.takeScreenshot()
        val dir=java.io.File(instrumentation.targetContext.filesDir,"qa-screens").apply { mkdirs() }
        val file=java.io.File(dir,name)
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
    }

}
