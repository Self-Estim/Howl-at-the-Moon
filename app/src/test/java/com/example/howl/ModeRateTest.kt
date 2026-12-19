package com.example.howl

import org.junit.Assert.*
import org.junit.Test

class ModeRateTest {
    @Test fun migratesPreviousRateOnceAndKeepsIndependentSavedValues() {
        assertEquals(mapOf("activity_playback_speed" to 1f, "generator_playback_speed" to 1f), RatePolicy.migration(emptyMap()))
        val migrated = RatePolicy.migration(mapOf("player_playback_speed" to "2.5", "activity_playback_speed" to ".5"))
        assertEquals(.5f, migrated["activity_playback_speed"]!!, 0f)
        assertEquals(2.5f, migrated["generator_playback_speed"]!!, 0f)
        assertEquals(1f, RatePolicy.valid(Float.NaN), 0f)
        assertEquals(4f, RatePolicy.valid(40f), 0f)
    }
    @Test fun fullMultiplicationDoesNotFlattenHighOrLowSpeeds() {
        assertEquals(8.0, RatePolicy.effective(2.0, 4f), 0.0)
        assertEquals(.025, RatePolicy.effective(.1, .25f), 0.0)
    }
    @Test fun everyGeneratorShapeStaysFiniteAndNormalizedAtAllSupportedRates() {
        for (shape in generatorWaveShapes) for (multiplier in listOf(.25, 1.0, 4.0)) {
            val manager = WaveManager()
            manager.addWave(CyclicalWave(shape), "test")
            manager.setSpeed(2.0)
            repeat(4000) {
                manager.update(.025, multiplier)
                val value = manager.getPosition("test")
                assertTrue("${shape.name} at $multiplier", value.isFinite() && value in 0.0..1.0)
            }
        }
    }
    @Test fun multiplierChangesPhaseWithoutResetAndSmoothingRemainsRealTime() {
        val shape = WaveShape("linear", listOf(WavePoint(0.0, 0.0), WavePoint(.99999, 1.0)), InterpolationType.LINEAR)
        val manager = WaveManager().apply { addWave(CyclicalWave(shape), "test"); setSpeed(1.0) }
        manager.update(.1, 1.0)
        val before = manager.getPosition("test")
        manager.update(0.0, 4.0)
        assertEquals(before, manager.getPosition("test"), 0.0)
        manager.update(.1, 4.0)
        assertEquals(.5 / .99999, manager.getPosition("test"), .00001)
        val other = WaveManager().apply { addWave(CyclicalWave(shape), "test"); setSpeed(1.0) }
        manager.setTargetSpeed(2.0, .1); other.setTargetSpeed(2.0, .1)
        repeat(100) { manager.update(.025, 4.0); other.update(.025, .25) }
        assertEquals(other.currentSpeed, manager.currentSpeed, 0.0)
    }
    @Test fun livePlayheadRateChangesPreservePositionInBothModes() {
        for (mode in Playhead.Mode.entries) {
            val head = Playhead().apply { setMode(mode); seek(12.0) }
            val position = head.position
            head.setSpeed(4.0)
            assertEquals(position, head.position, 0.0)
            head.setSpeed(.25)
            assertEquals(position, head.position, 0.0)
        }
    }
}
