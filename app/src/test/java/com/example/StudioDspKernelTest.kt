package com.example

import com.example.audio.StudioDspKernel
import com.example.model.StudioEffectsState
import com.example.model.speedToSemitones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class StudioDspKernelTest {

    private val testProfiles: List<Pair<String, StudioEffectsState>> = listOf(
        "Original" to StudioEffectsState(),
        "Slowed + Reverb" to StudioEffectsState(speed = 0.85f, reverb = 0.62f, bassBoost = 0.22f),
        "Ultra Slowed" to StudioEffectsState(speed = 0.68f, reverb = 0.78f, bassBoost = 0.40f, deepBass = 0.35f, echo = 0.14f),
        "Reverb" to StudioEffectsState(reverb = 0.70f),
        "Bass Boost" to StudioEffectsState(bassBoost = 0.80f),
        "Deep Bass" to StudioEffectsState(bassBoost = 0.50f, deepBass = 0.90f),
        "Echo" to StudioEffectsState(reverb = 0.12f, echo = 0.65f)
    )

    @Test
    fun allEffectProfilesProduceFiniteBoundedAudibleOutput() {
        val sampleRate = 44100
        for ((name, effects) in testProfiles) {
            val kernel = StudioDspKernel(sampleRate)
            kernel.reset(effects)

            var maxPeak = 0f
            var energy = 0.0
            for (i in 0 until sampleRate / 2) {
                val sample = (sin(2.0 * PI * 80.0 * i / sampleRate) * 0.45 +
                    sin(2.0 * PI * 440.0 * i / sampleRate) * 0.25).toFloat()
                kernel.processFrame(sample, sample, effects, i, snapImmediate = true)
                assertTrue("outL finite for $name", kernel.outL.isFinite())
                assertTrue("outR finite for $name", kernel.outR.isFinite())
                assertTrue("outL bounded for $name", abs(kernel.outL) <= 1.0f)
                assertTrue("outR bounded for $name", abs(kernel.outR) <= 1.0f)
                maxPeak = maxOf(maxPeak, abs(kernel.outL), abs(kernel.outR))
                energy += kernel.outL * kernel.outL + kernel.outR * kernel.outR
            }
            assertTrue("Expected audible output for $name, peak=$maxPeak", maxPeak > 0.1f)
            assertTrue("Expected non-zero energy for $name", energy > 10.0)
        }
    }

    @Test
    fun echoAndReverbProduceDecayTailAndFlushCleanlyWhenDisabled() {
        val sampleRate = 44100
        val kernel = StudioDspKernel(sampleRate)
        val echoState = StudioEffectsState(reverb = 0.12f, echo = 0.65f)
        kernel.reset(echoState)

        // Feed a short impulse burst
        for (i in 0 until 2000) {
            val x = (sin(2.0 * PI * 600.0 * i / sampleRate) * 0.6).toFloat()
            kernel.processFrame(x, x, echoState, i, snapImmediate = true)
        }

        // Measure tail while feeding silence (~0.5s covers 340ms L / 460ms R echo)
        var tailPeak = 0f
        for (i in 0 until sampleRate / 2) {
            kernel.processFrame(0f, 0f, echoState, i + 2000, snapImmediate = true)
            tailPeak = maxOf(tailPeak, abs(kernel.outL), abs(kernel.outR))
        }
        assertTrue("Echo should emit audible repeat tail, got $tailPeak", tailPeak > 0.05f)

        // Disable echo -> buffers should flush once
        val flat = StudioEffectsState()
        kernel.processFrame(0f, 0f, flat, 0, snapImmediate = true)

        // Re-enable echo with silence input -> no stale echo pop should remain
        var stalePeak = 0f
        for (i in 0 until sampleRate / 2) {
            kernel.processFrame(0f, 0f, echoState, i, snapImmediate = true)
            stalePeak = maxOf(stalePeak, abs(kernel.outL), abs(kernel.outR))
        }
        assertEquals("Stale echo buffer should be silent after disable", 0f, stalePeak, 1e-5f)
    }

    @Test
    fun reverbProducesDecayTail() {
        val sampleRate = 44100
        val kernel = StudioDspKernel(sampleRate)
        val reverbState = StudioEffectsState(reverb = 0.70f)
        kernel.reset(reverbState)

        for (i in 0 until 4000) {
            val x = (sin(2.0 * PI * 440.0 * i / sampleRate) * 0.5).toFloat()
            kernel.processFrame(x, x, reverbState, i, snapImmediate = true)
        }

        var tailPeak = 0f
        for (i in 0 until sampleRate / 2) {
            kernel.processFrame(0f, 0f, reverbState, i + 4000, snapImmediate = true)
            tailPeak = maxOf(tailPeak, abs(kernel.outL), abs(kernel.outR))
        }
        assertTrue("Reverb should emit decay tail, got $tailPeak", tailPeak > 0.02f)
    }

    @Test
    fun effectsStateHelpersReflectEffectChanges() {
        val flat = StudioEffectsState()
        assertTrue(flat.isFlat)
        assertFalse(flat.hasTailEffect())
        assertEquals(1.0f, flat.pitchFactor, 1e-4f)
        assertEquals(0.0f, flat.pitchSemitones, 1e-4f)

        val slowed = StudioEffectsState(speed = 0.85f, reverb = 0.62f, bassBoost = 0.22f)
        assertFalse(slowed.isFlat)
        assertTrue(slowed.hasTailEffect())
        assertEquals(slowed.speed, slowed.pitchFactor, 1e-4f)
        assertTrue(slowed.pitchSemitones < 0f)

        for ((name, state) in testProfiles) {
            assertEquals("pitchFactor locked to speed for $name", state.speed, state.pitchFactor, 1e-4f)
            assertEquals(
                "pitchSemitones matches speedToSemitones for $name",
                speedToSemitones(state.speed),
                state.pitchSemitones,
                1e-4f
            )
        }

        val bass = StudioEffectsState(bassBoost = 0.50f, deepBass = 0.90f)
        assertFalse(bass.isFlat)
        assertFalse(bass.hasTailEffect())
    }
}
