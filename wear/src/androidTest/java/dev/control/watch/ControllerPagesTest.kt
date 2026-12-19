package dev.control.watch

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.compose.material3.MaterialTheme
import dev.control.contract.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Real composition and gestures on the disposable small round Wear OS emulator. */
class ControllerPagesTest {
    @get:Rule val compose = createComposeRule()
    private val commands = mutableListOf<Command>()
    private val minutesSent = mutableListOf<Int>()
    private val wakeSent = mutableListOf<Boolean>()
    private var update: (ControlStatus) -> Unit = {}
    private var freshness: (Boolean) -> Unit = {}
    private var appearance: (Boolean) -> Unit = {}
    private val caps = listOf("adjust", "linked", "mute", "playback", Features.ACTIVITIES,
        Features.TIMER, Features.WAKE, Features.FILES, Features.SEEK, Features.GENERATOR,
        Features.DISPLAY, Features.ACTIVITY_PROBABILITY, Features.SWAP, Features.TRANSPORT)
    private val status = ControlStatus(ChannelStatus(200,200,1), ChannelStatus(30,80,1),
        muted = true, playing = true, ready = true, source = "activity", seekable = true,
        activityId = "a-1", sleep = SleepStatus(), wake = WakeStatus(canArm = true),
        generator = GeneratorStatus(.5,1.0,true), capabilities = caps, activityProbability = 50,
        display = DisplayStatus(temporaryAvailable = true), swapped = false)
    private fun render(value: ControlStatus = status, names: Boolean = true, large: Boolean = false) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if(large) 1.3f else 1f)) {
                MaterialTheme {
                    var live by remember { mutableStateOf(value) }
                    var fresh by remember { mutableStateOf(true) }
                    var painted by remember { mutableStateOf(true) }
                    update = { live = it }; freshness = { fresh = it }; appearance = { painted = it }
                    ControllerPages(WatchUiState(live, true, fresh, linked = true, message = "Connected",
                        namesVisible = names, presentationConnected = painted,
                        catalogs = mapOf("activities" to CatalogPage("activities", (1..20).map {
                            CatalogItem("a-$it", "Activity $it", if(live.display?.mode != DisplayMode.DISCREET) "Pattern $it" else null)
                        }), "files" to CatalogPage("files", listOf(CatalogItem("f", "File 1", if(live.display?.mode != DisplayMode.DISCREET) "Selected file" else null))))),
                        {_,_-> commands += Command.ADJUST}, {}, {commands += Command.MUTE},
                        {commands += Command.PLAYBACK}, {commands += Command.PLAYBACK}, {}, {_,_->},
                        {command,_,_,newValue,_,_,minutes ->
                            commands += command
                            if(command == Command.SLEEP_TIMER) minutesSent += minutes
                            if(command == Command.SWAP_CHANNELS) live = live.copy(swapped = newValue)
                        }, {command,percent,mode ->
                            commands += command
                            live = if(mode != null) live.copy(display = DisplayStatus(mode,true)) else live.copy(activityProbability = percent)
                        }, {commands += Command.CLOSE}, {}, {_,_->commands += Command.SEEK_POSITION},
                        {armed,_,_,_,_,_->wakeSent += armed})
                }
            }
        }
    }
    private fun eyes(label:String)=compose.onAllNodes(hasContentDescription(label) and hasAnyAncestor(hasTestTag("page-1")))
    private fun next() = move(0)
    private fun previous() = move(1)
    private fun move(index: Int) {
        val actions = compose.onNodeWithTag("pages").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions[index].action() }
        compose.waitForIdle()
    }
    @Test fun fivePagesKeepStopMuteAndSwapAndBrowseWithoutCommands() {
        render()
        listOf("Power","Player","Generator","Activity","Sleep/Wake").forEachIndexed { i, title ->
            compose.onNodeWithText("$title ${i+1}/5").assertIsDisplayed()
            compose.onAllNodesWithContentDescription("Pause").onLast().assertIsDisplayed()
            compose.onNodeWithContentDescription("Unmute").assertIsDisplayed()
            compose.onNodeWithContentDescription("Swap channels").assertIsEnabled()
            if(i<4) next()
        }
        assertTrue(commands.isEmpty()); screenshot("v9-timers.png")
    }
    @Test fun unsupportedPagesAreHiddenAndPlayerDoesNotRequireRecents() {
        render(status.copy(capabilities=listOf("adjust","mute","playback",Features.TRANSPORT)))
        compose.onNodeWithText("Power 1/2").assertIsDisplayed(); next()
        compose.onNodeWithText("Player 2/2").assertIsDisplayed()
        compose.onNodeWithText("Recent files").assertDoesNotExist(); next()
        compose.onNodeWithText("Power 1/2").assertIsDisplayed(); assertTrue(commands.isEmpty())
    }
    @Test fun oldestPhoneShowsOnlyPower() {
        render(status.copy(capabilities=listOf("adjust","mute","playback")))
        next(); compose.onNodeWithText("Power 1/1").assertIsDisplayed(); assertTrue(commands.isEmpty())
    }
    @Test fun interiorSwipesWrapAndEdgeSwipeExits() {
        render()
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.2f,centerY),Offset(width*.98f,centerY)) }
        compose.waitForIdle(); compose.onNodeWithText("Sleep/Wake 5/5").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { swipeLeft() }; compose.waitForIdle()
        compose.onNodeWithText("Power 1/5").assertIsDisplayed(); assertTrue(commands.isEmpty())
        compose.onNodeWithTag("pages").performTouchInput { swipe(Offset(width*.01f,centerY),Offset(width*.95f,centerY)) }
        compose.waitForIdle(); assertEquals(listOf(Command.CLOSE),commands)
    }
    @Test fun confirmedButtonPaintSurvivesRefreshButUnsafeTapsAreRejected() {
        render(status.copy(swapped=true))
        val swap=compose.onNodeWithContentDescription("Swap channels")
        val before=swap.captureToImage().asAndroidBitmap()
        repeat(3) {
            compose.runOnIdle { freshness(false) }; swap.assertIsNotEnabled()
            assertTrue(before.sameAs(swap.captureToImage().asAndroidBitmap()))
            swap.performTouchInput { click() }; assertTrue(commands.isEmpty())
            compose.onNodeWithContentDescription("Pause").assertIsEnabled()
            compose.runOnIdle { freshness(true) }; swap.assertIsEnabled()
        }
    }
    @Test fun swapIsExplicitAndDoesNotChangePowersOrPlay() {
        render(); val swap=compose.onNodeWithContentDescription("Swap channels")
        swap.performClick(); swap.assert(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription,"Swapped"))
        swap.performClick(); assertEquals(listOf(Command.SWAP_CHANNELS,Command.SWAP_CHANNELS),commands)
        compose.onNodeWithText("200").assertIsDisplayed(); compose.onNodeWithText("30").assertIsDisplayed()
    }
    @Test fun activityCommandsAreExplicitAndNamesStartBelowControls() {
        render(); repeat(3) { next() }
        eyes("Names hidden. Show names temporarily").onFirst().assertIsDisplayed()
        compose.onNodeWithContentDescription("Restart activity").performScrollTo().performClick()
        compose.onNodeWithTag("page-1").performScrollToIndex(1)
        compose.onNodeWithText("Activity 1").assertIsDisplayed().performClick()
        assertEquals(listOf(Command.RESTART_ACTIVITY,Command.SELECT_ACTIVITY),commands)
    }
    @Test fun showNamesNeverFlashesNumberAliasesWithoutAuthorization() {
        render(status.copy(display=DisplayStatus(DisplayMode.ALWAYS,true)),names=false); repeat(3) { next() }
        compose.onNodeWithText("Activity 1").assertDoesNotExist()
        compose.onNodeWithText("Pattern 1").assertDoesNotExist()
        compose.onNodeWithTag("page-1").performScrollToIndex(1)
        compose.onAllNodesWithText("…").onFirst().assertIsDisplayed()
    }
    @Test fun bottomEyeKeepsScrollDuringAllThreeModesAndPageReturn() {
        render(); repeat(3) { next() }
        val hidden="Names hidden. Show names temporarily"
        compose.onNodeWithTag("page-1").performScrollToIndex(21)
        val first=eyes(hidden).onLast().performScrollTo().assertIsDisplayed()
        val top=first.fetchSemanticsNode().boundsInRoot.top
        first.performClick()
        val temporary="Names temporarily shown. Always show names"
        eyes(temporary).onLast().assertIsDisplayed()
        assertEquals(top,eyes(temporary).onLast().fetchSemanticsNode().boundsInRoot.top,1f)
        eyes(temporary).onLast().performClick()
        next(); previous()
        eyes("Always Show. Hide names").onLast().assertIsDisplayed().performClick()
        assertEquals(top,eyes(hidden).onLast().fetchSemanticsNode().boundsInRoot.top,1f)
        screenshot("v9-eye-bottom.png")
    }
    @Test fun probabilityHasStableAccessibleControls() {
        render(); repeat(3) { next() }
        compose.onNodeWithContentDescription("Increase random change probability").performScrollTo().performClick()
        compose.onNodeWithText("0.51").assertIsDisplayed()
        assertEquals(listOf(Command.ACTIVITY_PROBABILITY),commands)
    }
    @Test fun playerShowsAllProgressAndPlayCountWithoutAButton() {
        render(status.copy(source="file",positionSeconds=25.0,durationSeconds=100.0,filePlays=3,playing=false))
        next()
        compose.onNodeWithText("Elapsed 0:25").assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithText("Left 1:15").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("25% played · Plays: 3").performScrollTo().assertIsDisplayed(); assertTrue(commands.isEmpty())
        screenshot("v9-player.png")
    }
    @Test fun unknownDurationDoesNotInventPercentages() {
        render(status.copy(positionSeconds=25.0,durationSeconds=null)); next()
        compose.onNodeWithText("Left —").performScrollTo().assertIsDisplayed(); assertTrue(commands.isEmpty())
    }
    @Test fun fileLoadIsStoppedAndSeekSendsOnlyOnRelease() {
        render(status.copy(source="file",durationSeconds=100.0,sourceToken="test",playbackSpeedPercent=100))
        next()
        val seek=compose.onNodeWithTag("playback-seek").performScrollTo().assertIsEnabled()
        seek.performTouchInput { down(Offset(width*.2f,height/2f)); moveTo(Offset(width*.65f,height/2f)) }
        assertTrue(commands.isEmpty()); seek.performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(listOf(Command.SEEK_POSITION),commands)
        compose.onNodeWithText("Player 2/5").assertIsDisplayed()
    }
    @Test fun recentFileSelectionSendsLoadWithoutPlay() {
        render(); next()
        compose.onNodeWithTag("page-3").performScrollToIndex(1)
        compose.onNodeWithText("File 1").assertIsDisplayed().performClick()
        compose.waitForIdle(); assertEquals(listOf(Command.LOAD_FILE),commands)
    }
    @Test fun generatorUsesMatchingIconsAndExplicitControls() {
        render(); repeat(2) { next() }
        compose.onNodeWithContentDescription("Play").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Random").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Increase speed B").performScrollTo().performClick()
        assertEquals(listOf(Command.SOURCE_PLAYBACK,Command.GENERATOR_RANDOM,Command.GENERATOR_SPEED),commands)
    }
    @Test fun timerStartStopAndRestartPrecedeAllEightPresets() {
        render(); repeat(4) { next() }
        for(minutes in listOf(90,120,180,240,300)) {
            compose.onAllNodesWithText("$minutes min").onLast().performScrollTo().performClick()
            assertTrue(commands.isEmpty())
        }
        compose.onNodeWithText("Start timer").performScrollTo().performClick(); assertEquals(listOf(300),minutesSent)
        compose.runOnIdle { update(status.copy(sleep=SleepStatus(300,17990))) }
        compose.onNodeWithText("Stop timer").performScrollTo().performClick()
        compose.onNodeWithText("Restart").performScrollTo().performClick()
        assertEquals(listOf(300,0,300),minutesSent)
        screenshot("v9-sleep-running.png")
    }
    @Test fun wakeSettingsRequireExplicitArmAndShowRestartNotice() {
        render(); repeat(4) { next() }
        compose.onNodeWithContentDescription("Wake settings").performClick()
        compose.onNodeWithText("A phone restart cancels Wake, including system updates.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase 07 h").performScrollTo().performClick()
        assertTrue(wakeSent.isEmpty())
        compose.onNodeWithText("Arm Wake").performScrollTo().performClick(); assertEquals(listOf(true),wakeSent)
        compose.runOnIdle { update(status.copy(wake=WakeStatus(atMillis=System.currentTimeMillis()+60_000,canArm=true))) }
        compose.onNodeWithText("Stop Wake").performScrollTo().performClick(); assertEquals(listOf(true,false),wakeSent)
        screenshot("v9-wake.png")
    }
    @Test fun firstSunTapOpensSettingsWithoutArmingADefault() {
        render()
        compose.onNodeWithContentDescription("Wake timer").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sleep/Wake 5/5").assertIsDisplayed()
        compose.onNodeWithText("Arm Wake").assertExists()
        assertTrue(wakeSent.isEmpty()); assertTrue(commands.isEmpty())
    }
    @Test fun largeTextKeepsSafetyTargetsAndHeadersReadable() {
        render(large=true)
        for(label in listOf("Increase A","Decrease A","Increase B","Decrease B","Unlink channels","Unmute","Swap channels","Pause")) {
            val target=compose.onNodeWithContentDescription(label).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$label target $target",target.width/compose.density.density>=47.9 && target.height/compose.density.density>=47.9)
        }
        screenshot("v9-power-large.png")
        repeat(4) { next() }; compose.onNodeWithText("Sleep/Wake 5/5").assertIsDisplayed()
    }
    @Test fun largerPillTextFitsPresetsAndActionsAtAccessibilityScale() {
        render(large=true); repeat(4) { next() }
        fun fits(label:String) {
            val node=compose.onAllNodesWithText(label,useUnmergedTree=true).onLast().performScrollTo()
            val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            compose.runOnIdle { assertTrue("$label fits",layouts.isNotEmpty() && layouts.none { it.hasVisualOverflow || it.isLineEllipsized(0) }) }
        }
        for(label in listOf("Start timer","90 min","120 min","180 min","240 min","300 min")) fits(label)
        previous(); previous(); fits("Auto change: On")
    }
    @Test fun longActiveTimerReadoutStillFitsItsIconButtonAtLargeText() {
        render(status.copy(sleep=SleepStatus(300,18000)),large=true)
        compose.onNodeWithContentDescription("Sleep timer").performScrollTo()
        val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("300m",useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        compose.runOnIdle { assertTrue(layouts.isNotEmpty() && layouts.none { it.hasVisualOverflow || it.isLineEllipsized(0) }) }
        screenshot("v9-timer-icon-large.png")
    }
    @Test fun perPhoneLinkAndCatalogSurviveStoreRecreation() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val prefs=WatchPreferences(context)
        prefs.setLinked("test-a",true); prefs.setLinked("test-b",false)
        prefs.saveActivities("test-a",7,CatalogPage("activities",listOf(CatalogItem("id","Activity 1","Name"))))
        val reopened=WatchPreferences(context)
        assertTrue(reopened.linked("test-a")); assertFalse(reopened.linked("test-b"))
        assertEquals(7L,reopened.activities("test-a")?.revision); assertNull(reopened.activities("test-b"))
    }
    private fun screenshot(name:String) {
        compose.waitForIdle()
        val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir=File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "qa-screens").apply { mkdirs() }
        File(dir,name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
}
