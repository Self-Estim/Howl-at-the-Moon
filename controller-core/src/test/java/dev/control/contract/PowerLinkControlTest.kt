package dev.control.contract
import org.junit.Test
import org.junit.Assert.*
class PowerLinkControlTest {
    private var now = 0L
    private var sequence = 0L
    private var calls = 0
    private var features = listOf(Features.POWER_LINK, Features.AUTO_LINK)
    private val host = object : ControlHost, PowerLinkHost {
        override fun status() = ControlStatus(ChannelStatus(10,70,1),ChannelStatus(20,70,1),false,false,true,
            capabilities=features, powerLinked=true, autoIncreaseLinked=true)
        override fun powerLink(linked: Boolean) { calls++ }
        override fun autoIncreaseLink(linked: Boolean) { calls++ }
        override fun adjust(channel: Int,direction: Int,linked: Boolean) { error("Unexpected power adjustment") }
        override fun mute(value: Boolean) { error("Unexpected mute") }
        override fun playback(value: Boolean) { error("Linking must not start playback") }
    }
    private val engine = ControlEngine(host,{true},{now}) { "g${sequence++}" }
    private fun request(command: Command,grant: String="",value: Boolean?=false) =
        ControlRequest("r${sequence++}",session="s",sequence=sequence,command=command,grant=grant,value=value)
    @Test fun linkCommandsAreExplicitDuplicateSafeAndDoNotChangePowerOrPlayback() {
        var reply=engine.handle("watch",request(Command.OPEN))
        for(command in listOf(Command.POWER_LINK,Command.AUTO_LINK)) {
            val req=request(command,reply.grant)
            reply=engine.handle("watch",req)
            assertNull(reply.error);assertEquals(reply,engine.handle("watch",req))
            assertEquals(10,reply.status!!.a.power);assertFalse(reply.status!!.playing)
        }
        assertEquals(2,calls)
    }
    @Test fun unsupportedAndExpiredLinkChangesAreNotApplied() {
        features=emptyList()
        var reply=engine.handle("watch",request(Command.OPEN))
        assertEquals("unsupported",engine.handle("watch",request(Command.POWER_LINK,reply.grant)).error)
        features=listOf(Features.POWER_LINK)
        reply=engine.handle("watch",request(Command.OPEN))
        now+=ControlProtocol.FRESH_MS
        assertEquals("expired",engine.handle("watch",request(Command.POWER_LINK,reply.grant)).error)
        assertEquals(0,calls)
    }
    @Test fun aMissingExplicitLinkValueIsRejected() {
        val reply=engine.handle("watch",request(Command.OPEN))
        assertEquals("invalid",engine.handle("watch",request(Command.AUTO_LINK,reply.grant,null)).error)
        assertEquals(0,calls)
    }
}
