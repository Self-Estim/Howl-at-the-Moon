package dev.control.watch

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.wear.compose.material3.MaterialTheme
import dev.control.contract.*
import org.junit.*
import org.junit.Assert.*

class PublicReleaseWatchUiTest {
    @get:Rule val compose=createComposeRule()
    private var update:(ControlStatus)->Unit={}
    private val commands=mutableListOf<Command>()
    private val status=ControlStatus(ChannelStatus(10,70,1),ChannelStatus(20,70,1),false,false,true,
        source="generator",activityId="a",currentFileId="one",selectedFileId="two",
        powerLinked=true,autoIncreaseLinked=true,autoIntervalA=120,autoIntervalB=120,
        capabilities=listOf(Features.SELECTION,Features.TRANSPORT,Features.FILES,Features.ACTIVITIES,
            Features.GENERATOR,Features.POWER_LINK,Features.AUTO_LINK,Features.AUTO_INTERVAL),
        display=DisplayStatus(DisplayMode.ALWAYS))
    private fun render(page:Int,value:ControlStatus=status,namesVisible:Boolean=true) { compose.setContent { MaterialTheme {
        var live by remember { mutableStateOf(value) }; update={live=it}
        ControllerPages(WatchUiState(live,true,true,linked=live.powerLinked==true,namesVisible=namesVisible,navigation=SavedNavigation(page=page),
            catalogs=mapOf("files" to CatalogPage("files",listOf(CatalogItem("one","File 1","File one"),CatalogItem("two","File 2","File two"))),
                "activities" to CatalogPage("activities",listOf(CatalogItem("a","Activity 1","First activity"),CatalogItem("b","Activity 2","Second activity"))))),
            {_,_->commands+=Command.ADJUST},{commands+=Command.POWER_LINK},{},{},{},{},{_,_->},
            {command,_,_,_,_,_,_->commands+=command})
    } } }
    @Test fun pageMovesBeforeReleaseAndReversingReturnsToTheOriginalPage() {
        render(4)
        val page=compose.onNodeWithTag("page-4")
        val initial=page.fetchSemanticsNode().positionInRoot.x
        compose.onNodeWithTag("pages").performTouchInput { down(Offset(width*.8f,centerY));moveTo(Offset(width*.55f,centerY),250) }
        compose.waitForIdle()
        assertTrue("Expected visible movement under the finger",page.fetchSemanticsNode().positionInRoot.x<initial-20)
        compose.onNodeWithTag("pages").performTouchInput { moveTo(Offset(width*.8f,centerY),250);up() }
        compose.waitForIdle();compose.onNodeWithText("Generator 3/4").assertIsDisplayed()
        compose.onNodeWithTag("pages").performTouchInput { down(Offset(width*.8f,centerY));moveTo(Offset(width*.4f,centerY),250);cancel() }
        compose.waitForIdle();compose.onNodeWithText("Generator 3/4").assertIsDisplayed()
        assertTrue(commands.isEmpty())
    }
    @Test fun selectedFileRemainsDistinctFromThePlayingFileAndSurvivesPause() {
        render(3)
        compose.onNodeWithTag("page-3").performScrollToIndex(1)
        compose.onNodeWithText("File two").performScrollTo().assertIsSelected()
        compose.onNodeWithText("File one").performScrollTo().assertIsNotSelected()
        compose.runOnIdle { update(status.copy(playing=true,source="file")) }
        compose.onNodeWithText("File two").performScrollTo().assertIsSelected()
        compose.onNodeWithText("\u25B6 File one").performScrollTo().assertIsNotSelected()
        compose.runOnIdle { update(status.copy(playing=false,muted=true)) }
        compose.onNodeWithText("File two").performScrollTo().assertIsSelected()
        assertTrue(commands.isEmpty())
    }
    @Test fun activitySelectionPersistsWhileAnotherModePlaysAndTracksReplacement() {
        render(1)
        compose.onNodeWithText("First activity").performScrollTo().assertIsSelected()
        compose.runOnIdle { update(status.copy(playing=true,activityId="b")) }
        compose.onNodeWithText("Second activity").performScrollTo().assertIsSelected()
        compose.onNodeWithText("First activity").performScrollTo().assertIsNotSelected()
        assertTrue(commands.isEmpty())
    }
    @Test fun chainControlsReflectThePhoneAndDoNotSendPowerOrPlaybackCommands() {
        render(0)
        compose.onNodeWithContentDescription("Unlink channels").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Unlink Auto increase").performScrollTo().performClick()
        assertEquals(listOf(Command.POWER_LINK,Command.AUTO_LINK),commands)
    }
    @Test fun discreetWakeSummaryNeverShowsTheActivityNameFromCachedStatus() {
        render(2,status.copy(capabilities=status.capabilities+Features.WAKE,
            display=DisplayStatus(DisplayMode.DISCREET),wake=WakeStatus(mode="activity",activityLabel="Private Wake activity")),false)
        compose.onNodeWithText("Private Wake activity").assertDoesNotExist()
        compose.onNodeWithText("Selected Wake activity").performScrollTo().assertExists()
    }

}
