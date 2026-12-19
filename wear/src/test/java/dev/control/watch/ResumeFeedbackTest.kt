package dev.control.watch
import dev.control.contract.*
import org.junit.Assert.*
import org.junit.Test
class ResumeFeedbackTest {
    private fun status(source: String, playing: Boolean = true) = ControlStatus(ChannelStatus(0,50,1), ChannelStatus(0,50,1), false, playing, true, source = source)
    @Test fun labelsOnlyConfirmedCrossPageResumesWithoutPrivateNames() {
        assertEquals("(Player)", resumePageNotice("file",status("file").copy(currentFileName="Private"),4,true))
        assertEquals("(Generator)",resumePageNotice("generator",status("generator"),0,true))
        assertEquals("(Activity)",resumePageNotice("activity",status("activity"),2,true))
        assertEquals("(Phone)",resumePageNotice("other",status("other"),0,true))
    }
    @Test fun failuresPausedMismatchedAndSamePageResponsesNeverAnnounceResume() {
        assertNull(resumePageNotice("file",status("file"),3,true))
        assertNull(resumePageNotice("file",status("file"),0,false))
        assertNull(resumePageNotice("file",status("file",false),0,true))
        assertNull(resumePageNotice("file",status("generator"),0,true))
        assertNull(resumePageNotice("file",null,0,true))
    }
}
