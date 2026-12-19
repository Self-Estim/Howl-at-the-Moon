package com.example.howl

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.howl.ui.theme.AppTheme
import org.junit.*

class PhoneModeSpeedUiTest {
    @get:Rule val compose = createComposeRule()
    @After fun cleanup() = compose.runOnIdle { Player.stopPlayer(); Player.switchPulseSource(null) }
    @Test fun changingToExternalSyncImmediatelyDisablesLocalRateEditing() {
        val remote = FunscriptPulseSource().apply { loadFromString("""{"actions":[{"at":0,"pos":0},{"at":1000,"pos":100}]}""", "Remote") }
        compose.runOnIdle { Player.stopPlayer(); Player.switchPulseSource(Generator); Prefs.playerPlaybackSpeed.value = 1f }
        compose.setContent { AppTheme { ModeSpeedControl("file") } }
        compose.onNodeWithContentDescription("Increase Player speed").assertIsEnabled()
        compose.runOnIdle { Player.switchPulseSource(remote) }
        compose.onNodeWithContentDescription("Increase Player speed").assertIsNotEnabled()
        compose.runOnIdle { Player.switchPulseSource(Generator) }
        compose.onNodeWithContentDescription("Increase Player speed").assertIsEnabled()
    }
}
