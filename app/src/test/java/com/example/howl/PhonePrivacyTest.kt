package com.example.howl
import dev.control.contract.DisplayMode
import dev.control.contract.DisplayPolicy
import org.junit.Assert.*
import org.junit.Test
class PhonePrivacyTest {
    @Test fun migrationKeepsNamesHiddenUnlessBothPriorSettingsShowNames() {
        assertEquals(DisplayMode.DISCREET, DisplayPolicy.migrate(false, false))
        assertEquals(DisplayMode.DISCREET, DisplayPolicy.migrate(true, false))
        assertEquals(DisplayMode.DISCREET, DisplayPolicy.migrate(false, true))
        assertEquals(DisplayMode.ALWAYS, DisplayPolicy.migrate(true, true))
    }
}
