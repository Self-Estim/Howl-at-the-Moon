package com.example.howl

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.howl.ui.theme.AppTheme
import org.junit.*
import org.junit.Assert.*

class PhonePrivacyUiTest {
    @get:Rule val compose = createComposeRule()
    @After fun cleanup() = compose.runOnIdle { Player.stopPlayer(); Player.switchPulseSource(null); PhonePrivacy.set(PhonePrivacyMode.ALWAYS) }
    @Test fun currentlyPlayingTitleIsNeutralInDiscreetAndBackgroundEndsTemporaryReveal() {
        val source = FunscriptPulseSource().apply { loadFromString("""{"actions":[{"at":0,"pos":0},{"at":60000,"pos":100}]}""", "Private current file") }
        compose.runOnIdle {
            assertTrue(OutputManager.outputs.value.isEmpty())
            PhonePrivacy.set(PhonePrivacyMode.DISCREET)
            Player.switchPulseSource(source); Player.startPlayer()
        }
        val model = PlayerViewModel()
        compose.setContent { AppTheme { PlayerPanel(model, {}) } }
        compose.onNodeWithText("Private current file").assertDoesNotExist()
        compose.onNodeWithText("Player file").assertExists()
        compose.runOnIdle { assertTrue(Player.playerState.value.isPlaying); PhonePrivacy.reveal() }
        compose.onNodeWithText("Private current file").assertExists()
        compose.runOnIdle { PhonePrivacy.background() }
        compose.onNodeWithText("Private current file").assertDoesNotExist()
        compose.onNodeWithText("Player file").assertExists()
    }
}
