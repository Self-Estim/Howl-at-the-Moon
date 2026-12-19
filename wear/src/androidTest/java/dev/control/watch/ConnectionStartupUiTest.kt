package dev.control.watch

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.wear.compose.material3.MaterialTheme
import dev.control.contract.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class ConnectionStartupUiTest {
    @get:Rule val compose = createComposeRule()
    @Test fun missingPhoneShowsGuidanceWithoutInventingControls() {
        compose.setContent { MaterialTheme { ControllerPages(WatchUiState(message="Phone unavailable"),{_,_->},{},{},{},{},{},{_,_->},{_,_,_,_,_,_,_->}) } }
        compose.onNodeWithText("Phone unavailable").assertIsDisplayed()
        compose.onNodeWithText("Open Howl at the Moon on your paired phone. Check paired watch control there.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase A").assertDoesNotExist()
    }
    @Test fun disabledPhoneControlIsActionableAndRetryIsExplicit() {
        var retries=0
        compose.setContent { MaterialTheme { WatchStartingFrame("Enable watch control on phone") { retries++ } } }
        compose.onNodeWithText("Watch control is off").assertIsDisplayed()
        compose.onNodeWithText("In Moon: Settings → Remote access → Allow paired watch control.").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertEquals(1,retries)
    }
    @Test fun listenerFailureOffersRetryInsteadOfAnEndlessStartingLabel() {
        compose.setContent { MaterialTheme { WatchStartingFrame("Wear services unavailable") } }
        compose.onNodeWithText("Watch connection unavailable").assertIsDisplayed()
        compose.onNodeWithText("Retry").assertIsDisplayed()
        compose.onNodeWithText("Starting Control…").assertDoesNotExist()
    }
    @Test fun firstPhoneReplyOpensTheSavedPageDirectly() {
        var connected by mutableStateOf(false)
        compose.setContent { MaterialTheme {
            val status=ControlStatus(ChannelStatus(12,70,1),ChannelStatus(20,70,1),false,false,true,
                capabilities=listOf(Features.GENERATOR,Features.FILES,Features.ACTIVITIES))
            ControllerPages(if(connected) WatchUiState(status,true,true,navigation=SavedNavigation(page=4))
                else WatchUiState(message="Awaiting phone"),{_,_->},{},{},{},{},{},{_,_->},{_,_,_,_,_,_,_->})
        } }
        compose.onNodeWithText("Waiting for phone…").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase A").assertDoesNotExist()
        compose.runOnIdle { connected=true }
        compose.onNodeWithText("Generator 3/4").assertIsDisplayed()
        compose.onNodeWithTag("watch-starting").assertDoesNotExist()
    }
}
