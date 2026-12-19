package dev.control.watch

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test

/** Runs on the unpaired disposable watch: first controls do not require a phone response. */
class StartupTest {
    @get:Rule val compose = createAndroidComposeRule<ControlActivity>()

    @Test fun controlScreenAppearsWithoutAReachablePhoneAndDoesNotInventPower() {
        compose.onNodeWithTag("watch-starting").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase A").assertDoesNotExist()
        compose.onAllNodesWithText("—").assertCountEquals(0)
        compose.onNodeWithContentDescription("Stop").assertDoesNotExist()
    }

    @Test fun screenLeaseIsReleasedOnBackgroundAndAfterOneMinuteIdle() {
        val flag = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        compose.runOnIdle { org.junit.Assert.assertTrue(compose.activity.window.attributes.flags and flag != 0) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.onActivity { org.junit.Assert.assertEquals(0, it.window.attributes.flags and flag) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        Thread.sleep(61_000)
        compose.activityRule.scenario.onActivity { org.junit.Assert.assertEquals(0, it.window.attributes.flags and flag) }
    }

    @Test fun repeatedBackgroundAndReopenKeepsTheControlFrameAvailableWithoutPhoneFeedback() {
        repeat(3) {
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            compose.onNodeWithTag("watch-starting").assertIsDisplayed()
            compose.onNodeWithContentDescription("Increase A").assertDoesNotExist()
            compose.onAllNodesWithText("—").assertCountEquals(0)
        }
    }
}
