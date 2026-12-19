package dev.control.watch

import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.wear.compose.material3.MaterialTheme
import dev.control.contract.*
import org.junit.*
import org.junit.Assert.*

class NextBuildWatchUiTest {
    @get:Rule val compose = createComposeRule()
    private var update: (ControlStatus) -> Unit = {}
    private val modes = mutableListOf<Pair<String, Int>>()
    private val commands = mutableListOf<Command>()
    private val initial = ControlStatus(ChannelStatus(0,50,1), ChannelStatus(0,50,1), false, true, true,
        source = "file", capabilities = listOf(Features.TRANSPORT, Features.FILES, Features.ACTIVITIES,
            Features.GENERATOR, Features.TIMER, Features.WAKE, Features.MODE_RATES, Features.TIMER_ACKNOWLEDGMENT, Features.OUTPUTS),
        display = DisplayStatus(DisplayMode.ALWAYS), currentFileId = "current", currentFileName = "Private playing file",
        modeRates = ModeRateStatus(100, 150, 200), activityId = "a", sleep = SleepStatus(),
        timerAcknowledgment = TimerAcknowledgmentStatus("v1", "Warning test", "Acknowledgment test", false),
        outputs = listOf(OutputConnectionStatus("one", "Output one", "connected", batteryPercent = 80),
            OutputConnectionStatus("two", "Output two", "connected")))
    private fun render(value: ControlStatus = initial, nav: SavedNavigation? = null) {
        compose.setContent { MaterialTheme {
            var status by remember { mutableStateOf(value) }
            update = { status = it }
            ControllerPages(WatchUiState(status, true, true, navigation = nav, catalogs = mapOf(
                "files" to CatalogPage("files", listOf(CatalogItem("older", "File 1", "Older file"), CatalogItem("current", "File 2", "Private playing file"))),
                "activities" to CatalogPage("activities", listOf(CatalogItem("a", "Activity 1", "Private activity"))))),
                { _, _ -> }, {}, {}, {}, {}, {}, { _, _ -> },
                { command, _, _, _, _, _, _ -> commands += command },
                modeSpeed = { mode, percent -> modes += mode to percent })
        } }
    }
    private fun next() {
        val actions = compose.onNodeWithTag("pages").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions[0].action() }; compose.waitForIdle()
    }
    @Test fun playingFileIsFirstAndSelectionPersistsWhenAnotherModePlays() {
        render(); next()
        compose.onNodeWithText("Private playing file").assertExists()
        compose.onNodeWithTag("page-3").performScrollToIndex(1)
        val selected = compose.onNodeWithText("▶ Private playing file").assertIsSelected()
        assertTrue(selected.fetchSemanticsNode().boundsInRoot.top < compose.onNodeWithText("Older file").fetchSemanticsNode().boundsInRoot.top)
        compose.runOnIdle { update(initial.copy(source = "generator")) }
        compose.onNodeWithText("▶ Private playing file").assertDoesNotExist()
        compose.onNodeWithText("Private playing file").assertIsSelected()
        next(); compose.onNodeWithText("Playing").assertExists()
        next(); compose.onNodeWithText("Inactive").assertExists()
    }
    @Test fun discreetCurrentFileTitleAndListNeverRevealNames() {
        render(initial.copy(display = DisplayStatus(DisplayMode.DISCREET))); next()
        compose.onNodeWithText("Private playing file").assertDoesNotExist()
        compose.onNodeWithText("Player file").assertExists()
        compose.onNodeWithTag("page-3").performScrollToIndex(1)
        compose.onNodeWithText("▶ File 2").assertIsSelected()
    }
    @Test fun inactiveActivityRateUsesItsOwnCommandWithoutPlayback() {
        render(); repeat(3) { next() }
        compose.onNodeWithContentDescription("Increase activity speed").performScrollTo().performClick()
        assertEquals(listOf("activity" to 175), modes); assertTrue(commands.isEmpty())
        compose.onNodeWithText("Inactive").performScrollTo().assertExists()
    }
    @Test fun acknowledgmentDisablesArmingAndPresetSelectionClearsWhenDurationMovesAway() {
        render(); repeat(4) { next() }
        compose.onNodeWithText("Start timer").performScrollTo().assertIsNotEnabled()
        compose.onNode(hasText("90 min") and hasClickAction()).performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Increase 90 min").performScrollTo().performClick()
        compose.onNode(hasText("90 min") and hasClickAction()).performScrollTo().assertIsNotSelected()
        compose.onNodeWithContentDescription("Accept Sleep/Wake risks").performScrollTo().performClick()
        assertEquals(listOf(Command.TIMER_ACKNOWLEDGMENT), commands)
        compose.runOnIdle { update(initial.copy(timerAcknowledgment = initial.timerAcknowledgment!!.copy(accepted = true))) }
        compose.onNodeWithText("Start timer").performScrollTo().assertIsEnabled()
    }
    @Test fun revisedLongWarningCanScrollToAcceptanceWithoutArming() {
        val acknowledgment = initial.timerAcknowledgment!!.copy(version = "sleep-wake-injury-2",
            warning = "Warning: During sleep, electrodes and wires can migrate, become disconnected, entangle or strangulate body parts, creating unexpected results and risks of injury to areas which may have become desensitized/numb, making a user unable to feel the injury as it becomes more serious through the night. Conductive gels can also dry, creating unexpected results and risks of injury. Use Sleep or Wake features at your own risk.", accepted = false)
        render(initial.copy(timerAcknowledgment = acknowledgment), SavedNavigation(page = 2))
        compose.onNodeWithContentDescription("Accept Sleep/Wake risks").performScrollTo().assertIsOff().performClick()
        assertEquals(listOf(Command.TIMER_ACKNOWLEDGMENT), commands)
        compose.onNodeWithText("Start timer").performScrollTo().assertIsNotEnabled()
    }
    @Test fun outputBatteryLabelsDistinguishUnknownAndMultipleOutputs() {
        render()
        compose.onNodeWithContentDescription("Output device battery 80 percent").performScrollTo().assertExists()
        compose.onNodeWithContentDescription("Output device battery unknown").performScrollTo().assertExists()
    }
    @Test fun navigationIsPerPhoneAndExpiresAfterFiveMinutes() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = WatchPreferences(context)
        prefs.saveNavigation("nav-a", SavedNavigation(page = 4, scroll = mapOf("4" to listOf(3, 10))))
        assertEquals(4, WatchPreferences(context).navigation("nav-a")?.page)
        assertNull(prefs.navigation("nav-b"))
        val store = context.getSharedPreferences("watch_preferences", android.content.Context.MODE_PRIVATE)
        val saved = prefs.navigation("nav-a")!!
        store.edit().putString("navigation_nav-a", kotlinx.serialization.json.Json.encodeToString(saved.copy(closedAt = android.os.SystemClock.elapsedRealtime() - 300001))).commit()
        assertNull(prefs.navigation("nav-a"))
    }
    @Test fun restoresStablePageIdRatherThanOldVisiblePosition() {
        render(nav = SavedNavigation(page = 1))
        compose.onNodeWithText("Activity 4/5").assertIsDisplayed()
    }
}
