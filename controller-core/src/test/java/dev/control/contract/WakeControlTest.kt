package dev.control.contract

import org.junit.Assert.*
import org.junit.Test

class WakeControlTest {
    private class Host : ControlHost, WakeControlHost {
        var calls = 0
        override fun status() = ControlStatus(ChannelStatus(20, 60, 1), ChannelStatus(25, 60, 1), false, false, true,
            capabilities = listOf(Features.WAKE))
        override fun adjust(channel: Int, direction: Int, linked: Boolean) { fail() }
        override fun mute(value: Boolean) { }
        override fun playback(value: Boolean) { fail("Arming must not start playback") }
        override fun wakeTimer(armed: Boolean, hour: Int, minute: Int, mode: String, powerA: Int?, powerB: Int?) { calls++ }
    }
    @Test fun armIsExplicitAndDuplicateCannotArmAgain() {
        val host = Host(); var nonce = 0
        val engine = ControlEngine(host, { true }, { 0L }) { "g-${nonce++}" }
        val open = engine.handle("w", ControlRequest("open", session = "s", sequence = 0, command = Command.OPEN))
        val arm = ControlRequest("arm", session = "s", sequence = 1, grant = open.grant, command = Command.WAKE_TIMER,
            value = true, wakeHour = 7, wakeMinute = 30, wakeMode = "activity")
        assertNull(engine.handle("w", arm).error); assertNull(engine.handle("w", arm).error)
        assertEquals(1, host.calls)
    }
    @Test fun staleArmAndOutOfRangeSettingsAreRejected() {
        val host = Host(); var nonce = 0; var now = 0L
        val engine = ControlEngine(host, { true }, { now }) { "g-${nonce++}" }
        val open = engine.handle("w", ControlRequest("open", session = "s", sequence = 0, command = Command.OPEN))
        val arm = ControlRequest("arm", session = "s", sequence = 1, grant = open.grant, command = Command.WAKE_TIMER,
            value = true, wakeHour = 25)
        assertEquals("invalid", engine.handle("w", arm).error)
        now = ControlProtocol.FRESH_MS
        assertEquals("expired", engine.handle("w", arm.copy(id = "late", sequence = 2, wakeHour = 7)).error)
        assertEquals(0, host.calls)
    }
    @Test fun anOldHostDoesNotAcquireWakeSupportByDefault() {
        assertFalse(Features.WAKE in ControlStatus(ChannelStatus(0, 30, 1), ChannelStatus(0, 30, 1), false, false, false).capabilities)
    }
}
