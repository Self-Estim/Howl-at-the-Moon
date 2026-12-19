package com.example.howl

import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.json.Json

class WakePlanTest {
    private val plan = WakePlan("once", 10_000, 3, WakeSelection("activity", "Example", activity = "LICKS"), 20, 25)
    @Test fun onlyDueAvailableUnmutedIdlePlaybackIsAdmitted() {
        assertNull(wakeAdmission(plan, 10_000, 3, false, false, true))
        assertNotNull(wakeAdmission(plan, 9_999, 3, false, false, true))
        assertNotNull(wakeAdmission(plan, 40_001, 3, false, false, true))
    }
    @Test fun rebootNeverRestoresAnArmedWake() { assertNotNull(wakeAdmission(plan, 10_000, 4, false, false, true)) }
    @Test fun anExistingPlaybackSessionWins() { assertNotNull(wakeAdmission(plan, 10_000, 3, true, false, true)) }
    @Test fun muteAndUnavailableOutputCannotQueuePlayback() {
        assertNotNull(wakeAdmission(plan, 10_000, 3, false, true, true))
        assertNotNull(wakeAdmission(plan, 10_000, 3, false, false, false))
    }
    @Test fun frozenSourceAndPowersSurviveSerialization() {
        val restored = Json.decodeFromString<WakePlan>(Json.encodeToString(plan))
        assertEquals(plan, restored)
    }
    @Test fun wakeEnvelopeStartsOnFirstOutputAndTakesTenSeconds() {
        var now = 100L
        val fade = WakeEnvelope { now }
        assertEquals(1f, fade.gain(), 0f)
        fade.begin(); now = 9_000
        assertEquals(0f, fade.gain(), 0f)
        now += 5_000; assertEquals(.5f, fade.gain(), .0001f)
        now += 5_000; assertEquals(1f, fade.gain(), 0f); assertFalse(fade.active)
    }
    @Test fun stoppingWakeEnvelopeDoesNotLeaveAStaleRamp() {
        var now = 0L; val fade = WakeEnvelope { now }
        fade.begin(); fade.gain(); now = 1_000; fade.cancel()
        assertEquals(1f, fade.gain(), 0f)
        fade.begin(); assertEquals(0f, fade.gain(), 0f)
    }
    @Test fun ordinaryRampAndWakeRampCanBeIndependent() {
        var now = 0L
        val ordinary = GeneralStartRamp { now }; val wake = WakeEnvelope { now }
        ordinary.arm(false, 50, 50); wake.begin()
        assertEquals(1f, ordinary.gain(), 0f); assertEquals(0f, wake.gain(), 0f)
        now = 5_000
        assertEquals(.5f, minOf(ordinary.gain(), wake.gain()), .0001f)
    }
}
