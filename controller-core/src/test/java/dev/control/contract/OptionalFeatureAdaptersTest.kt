package dev.control.contract

import org.junit.Assert.*
import org.junit.Test

class OptionalFeatureAdaptersTest {
    private var now = 0L
    private var counter = 0
    private var calls = 0
    private var capability = listOf(Features.MODE_RATES, Features.TIMER_ACKNOWLEDGMENT, Features.AUTO_INTERVAL)
    private val host = object : ControlHost, ModeRateHost, TimerAcknowledgmentHost, AutoIntervalHost {
        override fun status() = ControlStatus(ChannelStatus(10,50,1), ChannelStatus(20,50,1), false, false, true,
            capabilities = capability, timerAcknowledgment = TimerAcknowledgmentStatus("v1", "Warning", "Accept"))
        override fun modeSpeed(mode: String, percent: Int) { calls++ }
        override fun acknowledgeTimers(version: String, accepted: Boolean) { calls++ }
        override fun autoInterval(channel: Int, seconds: Int) { calls++ }
        override fun adjust(channel: Int, direction: Int, linked: Boolean) { }
        override fun mute(value: Boolean) { }
        override fun playback(value: Boolean) { }
    }
    private val engine = ControlEngine(host, { true }, { now }) { "g${counter++}" }
    private fun req(command: Command, grant: String = "", target: String = "file", percent: Int = 100,
        item: String = "v1", seconds: Int = 3600) = ControlRequest("r${counter++}", session = "s", sequence = counter.toLong(),
            command = command, grant = grant, target = target, percent = percent, item = item, value = true, minutes = seconds)
    private fun open() = engine.handle("watch", req(Command.OPEN))
    @Test fun modeCommandsAreBoundedExplicitDuplicateSafeAndDoNotStartPlayback() {
        var reply = open()
        for (mode in listOf("file", "activity", "generator")) {
            val request = req(Command.MODE_SPEED, reply.grant, target = mode, percent = 400)
            reply = engine.handle("watch", request)
            assertNull(reply.error); assertFalse(reply.status!!.playing)
            assertEquals(reply, engine.handle("watch", request))
        }
        assertEquals(3, calls)
        assertEquals("invalid", engine.handle("watch", req(Command.MODE_SPEED, reply.grant, target = "manual")).error)
    }
    @Test fun oldHostsDoNotAuthorizeOptionalCommandsAndExpiredCommandsNeverReplay() {
        capability = emptyList()
        assertEquals("unsupported", engine.handle("watch", req(Command.MODE_SPEED, open().grant)).error)
        capability = listOf(Features.MODE_RATES)
        val request = req(Command.MODE_SPEED, open().grant)
        now = ControlProtocol.FRESH_MS
        assertEquals("expired", engine.handle("watch", request).error)
        assertEquals(0, calls)
    }
    @Test fun acknowledgmentRequiresExactWordingVersionAndLongIntervalsAreValidated() {
        var reply = open()
        reply = engine.handle("watch", req(Command.TIMER_ACKNOWLEDGMENT, reply.grant, item = "old"))
        assertEquals("invalid", reply.error)
        reply = engine.handle("watch", req(Command.TIMER_ACKNOWLEDGMENT, reply.grant))
        assertNull(reply.error)
        reply = engine.handle("watch", req(Command.AUTO_INTERVAL, reply.grant, seconds = 3600))
        assertNull(reply.error)
        reply = engine.handle("watch", req(Command.AUTO_INTERVAL, reply.grant, seconds = 3700))
        assertEquals("invalid", reply.error); assertEquals(2, calls)
    }
    @Test fun currentFileNameIsRedactedWhenDisplayLeaseExpiresOrDisconnects() {
        val client = ControllerClient({ now }) { "c${counter++}" }
        val request = client.poll()
        client.receive(ControlResponse(request.id, session = request.session, revision = 1, grant = "g",
            status = host.status().copy(display = DisplayStatus(DisplayMode.ALWAYS), currentFileName = "Private name", wake = WakeStatus(activityLabel = "Private Wake activity"))))
        assertEquals("Private name", client.status?.currentFileName)
        now += ControlProtocol.DISPLAY_LEASE_MS
        client.tick()
        assertNull(client.status?.currentFileName)
        assertNull(client.status?.wake?.activityLabel)
        client.disconnect()
        assertNull(client.status?.currentFileName)
    }
}
