package dev.control.contract
import org.junit.Assert.*
import org.junit.Test
class SharedPrivacyTest {
    @Test fun phoneSelectionIsSharedWithWatchAndBackgroundClearsPhoneReveal() {
        var saved = DisplayMode.ALWAYS
        val p = DisplayPolicy({ 0L }, DisplayMode.DISCREET) { saved = it }
        p.phoneForeground(); p.enter("player", 1)
        p.setFromPhone(DisplayMode.TEMPORARY)
        assertEquals(DisplayMode.TEMPORARY, p.status().mode); assertTrue(p.showsNames())
        p.enter("activity", 3) // A watch view does not own a phone-initiated reveal.
        assertEquals(DisplayMode.TEMPORARY, p.status().mode)
        p.phoneBackground()
        assertEquals(DisplayMode.DISCREET, p.status().mode); assertFalse(p.showsNames())
        assertEquals(DisplayMode.DISCREET, saved)
    }
    @Test fun watchSelectionIsSharedAndItsPageOrLeaseEndHidesEverywhere() {
        var now = 0L
        val p = DisplayPolicy({ now }); p.phoneForeground(); p.enter("player", 1)
        p.set(DisplayMode.TEMPORARY)
        p.phoneBackground() // The watch still owns its active reveal.
        assertEquals(DisplayMode.TEMPORARY, p.status().mode)
        now = ControlProtocol.DISPLAY_LEASE_MS
        assertEquals(DisplayMode.DISCREET, p.status().mode)
        p.enter("activity", 3); p.set(DisplayMode.TEMPORARY); p.enter("wake", 4)
        assertEquals(DisplayMode.DISCREET, p.status().mode)
    }
    @Test fun alwaysIsSharedAndSurvivesBothScreensClosingAndRestart() {
        var saved = DisplayMode.DISCREET
        val p = DisplayPolicy({ 0L }) { saved = it }
        p.setFromPhone(DisplayMode.ALWAYS); p.phoneBackground(); p.close()
        assertEquals(DisplayMode.ALWAYS, p.status().mode)
        assertEquals(DisplayMode.ALWAYS, DisplayPolicy({ 0L }, saved).status().mode)
        p.enter("watch", 1); p.set(DisplayMode.DISCREET)
        assertEquals(DisplayMode.DISCREET, p.status().mode)
    }
    @Test fun temporaryNeverSurvivesRestartAndUnviewedWatchNeverGetsNames() {
        var saved = DisplayMode.ALWAYS
        val p = DisplayPolicy({ 0L }, DisplayMode.DISCREET) { saved = it }
        p.phoneForeground(); p.setFromPhone(DisplayMode.TEMPORARY)
        assertFalse(p.showsNames())
        assertEquals(DisplayMode.DISCREET, DisplayPolicy({ 0L }, saved).status().mode)
        p.phoneBackground()
        assertThrows(IllegalArgumentException::class.java) { p.setFromPhone(DisplayMode.TEMPORARY) }
    }
}
