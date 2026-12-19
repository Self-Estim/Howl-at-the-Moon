package com.example.howl
import org.junit.Test
import org.junit.Assert.*
class AutoIncreaseClockTest {
    @Test fun linkedChannelsShareOnePhaseEvenWhenTheSecondBecomesEligibleLater() {
        val clock = AutoIncreaseClock()
        assertEquals(false to false, clock.advance(119000, true, false, 120000, 120000, true))
        assertEquals(true to true, clock.advance(1000, true, true, 120000, 120000, true))
        assertEquals(false to false, clock.advance(1000, true, true, 120000, 120000, true))
    }
    @Test fun unlinkedChannelsKeepIndependentIntervalsAndIgnoreZeroChannels() {
        val clock = AutoIncreaseClock()
        assertEquals(true to false, clock.advance(5000, true, true, 5000, 10000, false))
        assertEquals(true to true, clock.advance(5000, true, true, 5000, 10000, false))
        assertEquals(false to true, clock.advance(10000, false, true, 5000, 10000, false))
    }
    @Test fun changingLinkModeOrResettingDoesNotReplayElapsedIncrements() {
        val clock = AutoIncreaseClock()
        clock.advance(4999, true, true, 5000, 10000, false)
        assertEquals(false to false, clock.advance(1, true, true, 5000, 10000, true))
        clock.reset()
        assertEquals(false to false, clock.advance(1, true, true, 5000, 10000, true))
    }
    @Test fun aLongFrameCanTriggerOnlyOneIncrementAndHasNoCatchUpQueue() {
        val clock = AutoIncreaseClock()
        assertEquals(true to true, clock.advance(Long.MAX_VALUE, true, true, 5000, 5000, true))
        assertEquals(false to false, clock.advance(1, true, true, 5000, 5000, true))
    }
}
