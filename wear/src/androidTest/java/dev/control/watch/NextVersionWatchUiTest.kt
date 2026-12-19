package dev.control.watch

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.wear.compose.material3.MaterialTheme
import dev.control.contract.*
import org.junit.*
import org.junit.Assert.*

class NextVersionWatchUiTest {
    @get:Rule val compose = createComposeRule()
    private var update: (ControlStatus) -> Unit = {}
    private val commands = mutableListOf<Command>()
    private var setReady: (Boolean) -> Unit = {}
    private var resumes = 0
    private val rates = mutableListOf<Pair<String,Int>>()
    private val status = ControlStatus(ChannelStatus(0,50,1),ChannelStatus(0,50,1),false,true,true,
        source="generator", capabilities=listOf(Features.TRANSPORT,Features.MODE_RATES,Features.GENERATOR,
            Features.ACTIVITIES,Features.TIMER,Features.WAKE,Features.TIMER_ACKNOWLEDGMENT),
        generator=GeneratorStatus(.5,1.0,false), modeRates=ModeRateStatus(),sleep=SleepStatus(),wake=WakeStatus(canArm=true),
        timerAcknowledgment=TimerAcknowledgmentStatus("v1","Risk warning","Risk checkbox",true))
    private fun render(value: ControlStatus = status, nav: SavedNavigation? = null) {
        compose.setContent { MaterialTheme {
            var live by remember { mutableStateOf(value) }; update = { live = it }
            var allowed by remember { mutableStateOf(true) }; setReady = { allowed = it }
            ControllerPages(WatchUiState(live,true,true,navigation=nav,controlsReady=allowed,pending=!allowed),{_,_->commands+=Command.ADJUST},{},{},{},{},{},{_,_->},
                { command,_,_,_,_,_,_->commands+=command },
                modeSpeed={mode,percent->rates+=mode to percent},footerPlayback={resumes++})
        } }
    }
    private fun next() {
        val actions=compose.onNodeWithTag("pages").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions[0].action() };compose.waitForIdle()
    }
    @Test fun actualSwipesWorkAcrossHeaderFooterAndCentralContentWithoutCommands() {
        render()
        val headerY=with(compose.density){6.dp.toPx()}
        val footerInset=with(compose.density){32.dp.toPx()}
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.80f,headerY),Offset(width*.30f,headerY),400) }
        compose.waitForIdle();compose.onNodeWithText("Player 2/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.80f,height-footerInset),Offset(width*.30f,height-footerInset),400) }
        compose.waitForIdle();compose.onNodeWithText("Generator 3/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.80f,centerY),Offset(width*.35f,centerY),500) }
        compose.waitForIdle();compose.onNodeWithText("Activity 4/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.35f,height-footerInset),Offset(width*.85f,height-footerInset),400) }
        compose.waitForIdle();compose.onNodeWithText("Generator 3/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.35f,headerY),Offset(width*.85f,headerY),400) }
        compose.waitForIdle();compose.onNodeWithText("Player 2/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.8f,height*.65f),Offset(width*.8f,height*.35f),400) }
        compose.waitForIdle();compose.onNodeWithText("Player 2/5").assertIsDisplayed()
        assertTrue(commands.isEmpty()); assertEquals(0,resumes)
    }
    @Test fun combinedRateControlResetsWithoutASeparatePillRow() {
        render();repeat(2){next()}
        val reset=compose.onNodeWithContentDescription("Reset generator speed to 1×").performScrollTo()
        assertTrue(reset.fetchSemanticsNode().boundsInRoot.width/compose.density.density>=48f)
        reset.performClick();assertEquals(listOf("generator" to 100),rates)
        compose.onNodeWithText("Reset 1×").assertDoesNotExist()
    }
    @Test fun generatorTextPillHasBrightReadableForegroundEvenWhenDisabled() {
        render();repeat(2){next()}
        val pill=compose.onNodeWithText("Auto change: Off").performScrollTo()
        repeat(2) { phase ->
            if (phase == 1) { compose.runOnIdle { setReady(false) }; pill.assertIsNotEnabled() }
            val bitmap=pill.captureToImage().asAndroidBitmap()
            var bright=0
            for (y in 0 until bitmap.height) for(x in 0 until bitmap.width) {
                val c=bitmap.getPixel(x,y)
                if (android.graphics.Color.red(c)>220 && android.graphics.Color.green(c)>220 && android.graphics.Color.blue(c)>220) bright++
            }
            assertTrue("Expected readable light text in phase $phase",bright>10)
        }
    }

    @Test fun quickIconsAreCenteredInsideTheirTargetsWithAndWithoutTimes() {
        render()
        fun check() {
            for(label in listOf("Auto increase","Sleep timer","Wake timer")) {
                val button=compose.onNodeWithContentDescription(label).performScrollTo().fetchSemanticsNode().boundsInRoot
                val icon=compose.onNodeWithTag("quick-$label-glyph",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
                assertEquals(label,button.center.x,icon.center.x,1f)
            }
        }
        check()
        compose.runOnIdle { update(status.copy(sleep=SleepStatus(30,1800),wake=WakeStatus(atMillis=System.currentTimeMillis()+60000,canArm=true))) }
        check()
    }
    @Test fun acceptedTimerDisclaimerIsAfterControlsAtFirstDisplay() {
        render(nav=SavedNavigation(page=2))
        val start=compose.onNodeWithText("Start timer").fetchSemanticsNode().positionInRoot.y
        val risk=compose.onNodeWithText("Risk warning").fetchSemanticsNode().positionInRoot.y
        assertTrue(risk>start)
        compose.onNodeWithText("Start timer").assertIsDisplayed()
    }
    @Test fun footerUsesGlobalResumeOnEveryPageWithoutChangingPage() {
        render(status.copy(playing=false));repeat(3){next()}
        compose.onAllNodesWithContentDescription("Play").onLast().performClick()
        assertEquals(1,resumes);assertTrue(commands.isEmpty())
        compose.onNodeWithText("Activity 4/5").assertIsDisplayed()
    }
    @Test fun unresolvedHostShowsNeutralStartupWithoutAnIntermediatePowerPage() {
        compose.setContent { MaterialTheme {
            ControllerPages(WatchUiState(navigation=SavedNavigation(page=4),contentReady=false),{_,_->},{},{},{},{},{},{_,_->},{_,_,_,_,_,_,_->})
        } }
        compose.onNodeWithTag("watch-starting").assertIsDisplayed()
        compose.onNodeWithText("Power 1/1").assertDoesNotExist()
    }
}
