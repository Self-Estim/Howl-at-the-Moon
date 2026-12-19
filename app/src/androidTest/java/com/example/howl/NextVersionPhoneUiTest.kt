package com.example.howl
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import com.example.howl.ui.theme.AppTheme
import org.junit.*
import org.junit.Assert.*
class NextVersionPhoneUiTest {
    @get:Rule val compose = createComposeRule()
    @Before fun setup() {
        compose.runOnIdle { TimerAcknowledgment.set(false); Player.stopPlayer(); PhonePrivacy.set(PhonePrivacyMode.DISCREET) }
    }
    @After fun cleanup() { compose.runOnIdle { TimerAcknowledgment.set(true); SleepTimer.set(0); WakeTimer.cancel(); PhonePrivacy.set(PhonePrivacyMode.ALWAYS) } }
    private fun render() { val model=MainOptionsViewModel(); compose.setContent { AppTheme { MainOptionsPanel(model) } } }
    @Test fun wakeOpensUnfocusedAtWarningAndFieldsAllowManualEntryAndArrows() {
        render(); compose.onNodeWithContentDescription("Wake timer").performClick()
        compose.onNodeWithText(TimerAcknowledgment.WARNING).assertIsDisplayed()
        compose.onNodeWithContentDescription("Wake hour").assertIsNotFocused()
        compose.onNodeWithContentDescription("Increase Wake hour").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Wake hour").assertIsNotFocused()
        compose.onNodeWithContentDescription("Wake hour").performScrollTo().performClick().performTextReplacement("10")
        compose.onNodeWithContentDescription("Wake hour").assertIsFocused()
        compose.onNodeWithText(TimerAcknowledgment.WARNING).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertNull(WakeTimer.plan()); assertFalse(Player.playerState.value.isPlaying) }
    }
    @Test fun acceptedWarningStartsBelowWakeSetupAndStaysThereOnReopen() {
        compose.runOnIdle { TimerAcknowledgment.set(true) }
        render()
        repeat(2) {
            compose.onNodeWithContentDescription("Wake timer").performClick()
            compose.onNodeWithText("Selection for next arming").assertIsDisplayed()
            val warning=compose.onNodeWithText(TimerAcknowledgment.WARNING).fetchSemanticsNode().positionInRoot.y
            val setup=compose.onNodeWithText("Selection for next arming").fetchSemanticsNode().positionInRoot.y
            assertTrue(warning>setup)
            compose.onNodeWithText("Cancel Wake").performClick()
        }
    }
    @Test fun privacyShortcutCyclesSharedPhoneAndWatchPolicy() {
        val watchBefore=Prefs.watchControl.value
        compose.setContent { AppTheme { PhonePrivacyToolbar() } }
        compose.onNodeWithContentDescription("Phone names hidden. Show names temporarily").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Phone names temporarily shown. Always show names").performClick()
        compose.onNodeWithContentDescription("Phone names always shown. Hide names").performClick()
        compose.runOnIdle { assertFalse(PhonePrivacy.namesVisible()); assertEquals(dev.control.contract.DisplayMode.DISCREET, WatchDisplay.status().mode); assertEquals(watchBefore,Prefs.watchControl.value) }
    }
}
