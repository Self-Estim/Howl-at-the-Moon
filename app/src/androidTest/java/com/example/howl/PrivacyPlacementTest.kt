package com.example.howl

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.*
import org.junit.Assert.*

/** Full edge-to-edge Activity, not an isolated toolbar preview. */
class PrivacyPlacementTest {
    @get:Rule val compose = createAndroidComposeRule<HowlActivity>()
    @Before fun setup() {
        compose.waitUntil(10000) { HowlApp.runtimeReady }
        compose.runOnIdle { PhonePrivacy.set(PhonePrivacyMode.DISCREET); Player.stopPlayer(); Player.switchPulseSource(null) }
    }
    @Test fun playerAndActivityEyesAreBelowStatusBarAndTimerCloseNeedsNoScroll() {
        val eye = compose.onNodeWithContentDescription("Phone names hidden. Show names temporarily").assertIsDisplayed()
        val bounds = eye.fetchSemanticsNode().boundsInRoot
        val top = ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
            ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
        assertTrue("Privacy shortcut below system status bar", bounds.top >= top)
        assertTrue("48dp touch target", bounds.width / compose.density.density >= 48f)
        compose.onNodeWithText("Activity", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Phone names hidden. Show names temporarily").assertIsDisplayed()
        val reset = compose.onNodeWithContentDescription("Reset Activity speed to 1\u00d7").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("Activity rate reset retains its touch target", reset.width / compose.density.density >= 48f)
        compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithContentDescription("Close Sleep/Wake").assertIsDisplayed().performClick()
    }
}
