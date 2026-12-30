package com.example

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
import com.example.audio.AudioVisualizerAnalyzer
import com.example.audio.VelvetAudioProcessorChain
import com.example.audio.VelvetDspAudioProcessor
import com.example.model.AudioEffectsState
import com.example.model.EQ_BAND_COUNT
import com.example.model.EQ_BAND_FREQS_HZ
import com.example.model.EqPreset
import com.example.model.MAX_PLAYBACK_SPEED
import com.example.model.MIN_PLAYBACK_SPEED
import com.example.model.ReverbMode
import com.example.model.normalizeEqBands
import com.example.model.speedToSemitones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(UnstableApi::class)
class VelvetDspAudioProcessorTest {

    private fun configureProcessor(
        processor: VelvetDspAudioProcessor,
        sampleRate: Int = 44100,
        channels: Int = 2,
        encoding: Int = C.ENCODING_PCM_16BIT
    ) {
        val out = processor.configure(AudioFormat(sampleRate, channels, encoding))
        assertEquals(sampleRate, out.sampleRate)
        assertEquals(channels, out.channelCount)
        assertEquals(encoding, out.encoding)
        processor.flush()
    }

    private fun generateSinePcm16(
        freqHz: Float,
        sampleRate: Int = 44100,
        frames: Int = 4410,
        amplitude: Float = 0.45f
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(frames * 2 * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude * 32767.0)
                .roundToInt()
                .coerceIn(-32768, 32767)
                .toShort()
            buf.putShort(s)
            buf.putShort(s)
        }
        buf.flip()
        return buf
    }

    private fun drainToShortSamples(processor: VelvetDspAudioProcessor, input: ByteBuffer): ShortArray {
        val collected = ArrayList<Short>(input.remaining() / 2 + 1024)
        while (input.hasRemaining()) {
            processor.queueInput(input)
            val out = processor.output
            while (out.remaining() >= 2) {
                collected.add(out.short)
            }
        }
        return collected.toShortArray()
    }

    private fun drainRms(samples: ShortArray, skipStartSamples: Int = 0): Double {
        if (samples.size <= skipStartSamples) return 0.0
        var sumSq = 0.0
        var count = 0
        for (i in skipStartSamples until samples.size) {
            val norm = samples[i] / 32768.0
            sumSq += norm * norm
            count++
        }
        return if (count == 0) 0.0 else sqrt(sumSq / count)
    }

    @Test
    fun defaultFlatPassthroughPreservesAudioWithoutClipping() {
        val processor = VelvetDspAudioProcessor()
        configureProcessor(processor)
        processor.updateEffectsState(AudioEffectsState())

        val input = generateSinePcm16(freqHz = 440f, frames = 4096, amplitude = 0.5f)
        val outSamples = drainToShortSamples(processor, input)
        assertTrue(outSamples.size >= 4096 * 2)

        val rms = drainRms(outSamples, skipStartSamples = 512)
        assertTrue("Expected RMS near 0.35, got $rms", rms in 0.30..0.40)
    }

    @Test
    fun tenBandEqBoostIncreasesTargetFrequencyEnergy() {
        val flatProc = VelvetDspAudioProcessor()
        configureProcessor(flatProc)
        flatProc.updateEffectsState(AudioEffectsState(masterEnabled = true, eqEnabled = false))
        val flatOut = drainToShortSamples(flatProc, generateSinePcm16(1000f, frames = 6000, amplitude = 0.25f))
        val flatRms = drainRms(flatOut, skipStartSamples = 2000)

        val boostedBands = MutableList(EQ_BAND_COUNT) { 0f }.apply {
            this[5] = 9.0f
        }
        val eqProc = VelvetDspAudioProcessor()
        configureProcessor(eqProc)
        eqProc.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                eqEnabled = true,
                eqBandsDb = boostedBands,
                eqPreampDb = 0f
            )
        )
        val eqOut = drainToShortSamples(eqProc, generateSinePcm16(1000f, frames = 6000, amplitude = 0.25f))
        val eqRms = drainRms(eqOut, skipStartSamples = 2000)

        assertTrue("1kHz EQ boost should raise 1kHz RMS ($eqRms > $flatRms)", eqRms > flatRms * 1.8)
    }

    @Test
    fun bassBoostEnhancesLowFrequencies() {
        val baseProc = VelvetDspAudioProcessor()
        configureProcessor(baseProc)
        baseProc.updateEffectsState(AudioEffectsState(masterEnabled = true, bassBoostEnabled = false))
        val baseOut = drainToShortSamples(baseProc, generateSinePcm16(75f, frames = 8000, amplitude = 0.22f))
        val baseRms = drainRms(baseOut, skipStartSamples = 2000)

        val bassProc = VelvetDspAudioProcessor()
        configureProcessor(bassProc)
        bassProc.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                bassBoostEnabled = true,
                bassIntensity = 0.85f
            )
        )
        val bassOut = drainToShortSamples(bassProc, generateSinePcm16(75f, frames = 8000, amplitude = 0.22f))
        val bassRms = drainRms(bassOut, skipStartSamples = 2000)

        assertTrue("Bass Boost should elevate 75Hz RMS ($bassRms > $baseRms)", bassRms > baseRms * 1.45)

        // Verify upper-bass punch (125Hz, key for phone speakers and earbuds)
        val punchBase = VelvetDspAudioProcessor()
        configureProcessor(punchBase)
        punchBase.updateEffectsState(AudioEffectsState(masterEnabled = true, bassBoostEnabled = false))
        val punchBaseRms = drainRms(
            drainToShortSamples(punchBase, generateSinePcm16(125f, frames = 8000, amplitude = 0.22f)),
            skipStartSamples = 2000
        )

        val punchBoost = VelvetDspAudioProcessor()
        configureProcessor(punchBoost)
        punchBoost.updateEffectsState(
            AudioEffectsState(masterEnabled = true, bassBoostEnabled = true, bassIntensity = 0.85f)
        )
        val punchBoostRms = drainRms(
            drainToShortSamples(punchBoost, generateSinePcm16(125f, frames = 8000, amplitude = 0.22f)),
            skipStartSamples = 2000
        )
        assertTrue(
            "Bass Boost should elevate 125Hz punch RMS ($punchBoostRms > $punchBaseRms)",
            punchBoostRms > punchBaseRms * 1.85
        )
    }

    @Test
    fun deepSpaceReverbProducesLongerTailThanRoom() {
        fun tailEnergyForMode(mode: ReverbMode): Double {
            val proc = VelvetDspAudioProcessor()
            configureProcessor(proc)
            proc.updateEffectsState(
                AudioEffectsState(
                    masterEnabled = true,
                    reverbEnabled = true,
                    reverbMode = mode,
                    reverbIntensity = 0.78f
                )
            )
            drainToShortSamples(proc, generateSinePcm16(520f, frames = 8820, amplitude = 0.55f))
            val silence = ByteBuffer.allocateDirect(26460 * 4).order(ByteOrder.LITTLE_ENDIAN)
            val tailSamples = drainToShortSamples(proc, silence)
            return drainRms(tailSamples, skipStartSamples = 12000)
        }

        val roomTail = tailEnergyForMode(ReverbMode.ROOM)
        val deepSpaceTail = tailEnergyForMode(ReverbMode.DEEP_SPACE)

        assertTrue("Room tail should be audible ($roomTail > 0)", roomTail > 0.002)
        assertTrue(
            "Deep Space tail ($deepSpaceTail) should exceed Room tail ($roomTail)",
            deepSpaceTail > roomTail * 1.25
        )
    }

    @Test
    fun varispeedSupportsSlowestPointTwoAndFastestTwoPointZeroWithLinkedPitch() {
        // Test 0.20x (slowest: ~5x longer output + deep negative pitch shift)
        val slowProc = VelvetDspAudioProcessor()
        val slowChain = VelvetAudioProcessorChain(slowProc)
        val slowState = AudioEffectsState(masterEnabled = true, slowedEnabled = true, speed = MIN_PLAYBACK_SPEED)
        assertEquals(0.20f, slowState.effectiveSpeed, 0.0001f)
        assertEquals(0.20f, slowState.effectivePitch, 0.0001f)
        assertTrue(speedToSemitones(0.20f) < -25f)

        slowProc.updateEffectsState(slowState)
        configureProcessor(slowProc)
        slowChain.applyPlaybackParameters(PlaybackParameters(0.20f, 0.20f))
        val inFrames = 4000
        val slowOut = drainToShortSamples(slowProc, generateSinePcm16(440f, frames = inFrames, amplitude = 0.40f))
        val slowOutFrames = slowOut.size / 2
        assertTrue("0.20x output frames ($slowOutFrames) should be ~5x input ($inFrames)", slowOutFrames > 18000)

        // Test 2.00x (fastest: ~0.5x shorter output + +12 semitones pitch shift)
        val fastProc = VelvetDspAudioProcessor()
        val fastChain = VelvetAudioProcessorChain(fastProc)
        val fastState = AudioEffectsState(masterEnabled = true, slowedEnabled = true, speed = MAX_PLAYBACK_SPEED)
        assertEquals(2.00f, fastState.effectiveSpeed, 0.0001f)
        assertEquals(2.00f, fastState.effectivePitch, 0.0001f)
        assertEquals(12.0f, speedToSemitones(2.00f), 0.05f)

        fastProc.updateEffectsState(fastState)
        configureProcessor(fastProc)
        fastChain.applyPlaybackParameters(PlaybackParameters(2.00f, 2.00f))
        val fastInFrames = 8000
        val fastOut = drainToShortSamples(fastProc, generateSinePcm16(440f, frames = fastInFrames, amplitude = 0.40f))
        val fastOutFrames = fastOut.size / 2
        assertTrue("2.00x output frames ($fastOutFrames) should be ~half input ($fastInFrames)", fastOutFrames in 3600..4400)
    }

    @Test
    fun softKneeLimiterPreventsClippingOnCombinedMaxBoosts() {
        val processor = VelvetDspAudioProcessor()
        configureProcessor(processor)
        processor.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                eqEnabled = true,
                eqPreampDb = 6.0f,
                eqBandsDb = List(EQ_BAND_COUNT) { 12.0f },
                bassBoostEnabled = true,
                bassIntensity = 1.0f,
                reverbEnabled = true,
                reverbMode = ReverbMode.AMBIENT,
                reverbIntensity = 0.9f
            )
        )

        val out = drainToShortSamples(processor, generateSinePcm16(120f, frames = 12000, amplitude = 0.92f))
        var maxSample = 0
        for (s in out) {
            val a = abs(s.toInt())
            if (a > maxSample) maxSample = a
        }
        assertTrue("Limiter must keep peak below full scale clipping ($maxSample <= 32767)", maxSample <= 32767)
        val telemetry = processor.getTelemetry()
        assertTrue("Clipping guard should trigger under extreme boosts", telemetry.isClippingGuardActive)
    }

    @Test
    fun masterBypassRestoresCleanSignal() {
        val processor = VelvetDspAudioProcessor()
        configureProcessor(processor)
        processor.updateEffectsState(
            AudioEffectsState(
                masterEnabled = false,
                slowedEnabled = true,
                speed = 0.55f,
                eqEnabled = true,
                eqBandsDb = List(EQ_BAND_COUNT) { 12.0f },
                bassBoostEnabled = true,
                bassIntensity = 1.0f,
                reverbEnabled = true,
                reverbIntensity = 1.0f
            )
        )

        val inputFrames = 4096
        val out = drainToShortSamples(processor, generateSinePcm16(440f, frames = inputFrames, amplitude = 0.45f))
        assertEquals(inputFrames * 2, out.size)
        val rms = drainRms(out, skipStartSamples = 512)
        assertTrue("Bypassed signal should stay near input RMS ($rms)", rms in 0.28..0.38)
    }

    @Test
    fun nanAndFloatEncodingSafetyDoesNotProduceCorruptSamples() {
        val processor = VelvetDspAudioProcessor()
        configureProcessor(processor, encoding = C.ENCODING_PCM_FLOAT)
        processor.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                eqEnabled = true,
                eqPreset = EqPreset.ROCK,
                eqBandsDb = listOf(Float.NaN, 12f, Float.POSITIVE_INFINITY, 0f, -5f),
                eqPreampDb = Float.NaN
            )
        )

        val frames = 1024
        val buf = ByteBuffer.allocateDirect(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            if (i in 10..15) {
                buf.putFloat(Float.NaN)
                buf.putFloat(Float.POSITIVE_INFINITY)
            } else {
                val s = (sin(2.0 * PI * 440.0 * i / 44100.0) * 0.4f).toFloat()
                buf.putFloat(s)
                buf.putFloat(s)
            }
        }
        buf.flip()

        while (buf.hasRemaining()) {
            processor.queueInput(buf)
            val out = processor.output
            while (out.remaining() >= 4) {
                val sample = out.float
                assertTrue("Output sample must be finite, got $sample", sample.isFinite())
                assertFalse(sample.isNaN())
            }
        }
    }

    @Test
    fun eqNormalizationAndVisualizerSafety() {
        assertEquals(10, EQ_BAND_FREQS_HZ.size)
        val legacy = listOf(6f, 3f, 0f, -3f, 6f)
        val upgraded = normalizeEqBands(legacy)
        assertEquals(EQ_BAND_COUNT, upgraded.size)
        assertEquals(6f, upgraded.first(), 0.01f)
        assertEquals(6f, upgraded.last(), 0.01f)

        val processor = VelvetDspAudioProcessor()
        val analyzer = AudioVisualizerAnalyzer(processor)
        val idleFrame = analyzer.sampleFrame(isPlaying = false)
        assertEquals(48, idleFrame.spectrum.size)
        assertEquals(96, idleFrame.waveform.size)
        assertTrue(idleFrame.rms.isFinite())
    }
}
