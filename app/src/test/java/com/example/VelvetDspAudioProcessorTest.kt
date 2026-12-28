package com.example

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.audio.AudioVisualizerAnalyzer
import com.example.audio.VelvetAudioProcessorChain
import com.example.audio.VelvetDspAudioProcessor
import com.example.model.AudioEffectsState
import com.example.model.EqPreset
import com.example.model.ReverbMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(UnstableApi::class)
class VelvetDspAudioProcessorTest {

    private fun processStereoSine(
        processor: VelvetDspAudioProcessor,
        freqHz: Float,
        amplitude: Float,
        frames: Int = 4096,
        sampleRate: Int = 44100
    ): ShortArray {
        val format = AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude * 32767.0).toInt().toShort()
            input.putShort(s)
            input.putShort(s)
        }
        input.flip()

        processor.queueInput(input)
        val out = processor.output
        val result = ShortArray(out.remaining() / 2)
        for (i in result.indices) {
            result[i] = out.short
        }
        return result
    }

    private fun processImpulse(
        processor: VelvetDspAudioProcessor,
        frames: Int = 4096,
        sampleRate: Int = 44100
    ): ShortArray {
        val format = AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        input.putShort(28000)
        input.putShort(28000)
        for (i in 1 until frames) {
            input.putShort(0)
            input.putShort(0)
        }
        input.flip()

        processor.queueInput(input)
        val out = processor.output
        val tail = ShortArray(out.remaining() / 2)
        for (i in tail.indices) tail[i] = out.short
        return tail
    }

    private fun rms(samples: ShortArray, start: Int = samples.size / 2): Float {
        var sum = 0.0
        var count = 0
        for (i in start until samples.size) {
            val n = samples[i] / 32768.0
            sum += n * n
            count++
        }
        return sqrt(sum / count.coerceAtLeast(1)).toFloat()
    }

    @Test
    fun `bass boost increases 60Hz sub energy compared to flat`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))
        val flatOut = processStereoSine(dsp, freqHz = 60f, amplitude = 0.25f)

        dsp.updateEffectsState(
            AudioEffectsState(masterEnabled = true, bassBoostEnabled = true, bassIntensity = 1.0f)
        )
        val bassOut = processStereoSine(dsp, freqHz = 60f, amplitude = 0.25f)

        assertTrue(
            "Expected Bass Boost RMS (${rms(bassOut)}) > Flat RMS (${rms(flatOut)})",
            rms(bassOut) > rms(flatOut) * 1.25f
        )
    }

    @Test
    fun `five band EQ and preamp boost target frequency cleanly`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))
        val flatMid = processStereoSine(dsp, freqHz = 910f, amplitude = 0.20f)

        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                eqEnabled = true,
                eqPreampDb = 2.0f,
                eqBandsDb = listOf(0f, 0f, 9.0f, 0f, 0f),
                eqPreset = EqPreset.CUSTOM
            )
        )
        val boostedMid = processStereoSine(dsp, freqHz = 910f, amplitude = 0.20f)

        assertTrue(
            "Expected 910Hz EQ boost RMS (${rms(boostedMid)}) > Flat RMS (${rms(flatMid)})",
            rms(boostedMid) > rms(flatMid) * 1.6f
        )
    }

    @Test
    fun `ten band EQ boosts 1kHz band cleanly and reports live DSP telemetry`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))
        val flatMid = processStereoSine(dsp, freqHz = 1000f, amplitude = 0.20f)
        val flatTelemetry = dsp.getTelemetry()
        assertTrue("Expected active peak telemetry > -40dB, got ${flatTelemetry.peakLeftDb}", flatTelemetry.peakLeftDb > -40f)

        val bands10 = MutableList(10) { 0f }
        bands10[5] = 9.0f // 1kHz band
        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                eqEnabled = true,
                eqPreampDb = 0f,
                eqBandsDb = bands10,
                eqPreset = EqPreset.CUSTOM
            )
        )
        val boostedMid = processStereoSine(dsp, freqHz = 1000f, amplitude = 0.20f)
        assertTrue(
            "Expected 1kHz 10-band EQ boost RMS (${rms(boostedMid)}) > Flat RMS (${rms(flatMid)})",
            rms(boostedMid) > rms(flatMid) * 1.6f
        )
    }

    @Test
    fun `stereo widener expands high frequency side difference while staying bounded`() {
        val dsp = VelvetDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        dsp.configure(format)
        dsp.flush()

        fun sideRmsForWidth(enabled: Boolean, width: Float): Float {
            dsp.updateEffectsState(
                AudioEffectsState(
                    masterEnabled = true,
                    stereoWidenerEnabled = enabled,
                    stereoWidth = width
                )
            )
            dsp.flush()
            val frames = 4096
            val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val l = (sin(2.0 * PI * 2000.0 * i / 44100.0) * 0.35 * 32767.0).toInt().toShort()
                val r = (sin(2.0 * PI * 2250.0 * i / 44100.0) * 0.35 * 32767.0).toInt().toShort()
                input.putShort(l)
                input.putShort(r)
            }
            input.flip()
            dsp.queueInput(input)
            val out = dsp.output
            var sumSq = 0.0
            var count = 0
            while (out.remaining() >= 4) {
                val l = out.short / 32768.0
                val r = out.short / 32768.0
                if (count > frames / 2) {
                    val side = (l - r) * 0.5
                    sumSq += side * side
                }
                count++
            }
            return sqrt(sumSq / (count - frames / 2).coerceAtLeast(1)).toFloat()
        }

        val narrowSide = sideRmsForWidth(enabled = true, width = 0.0f)
        val wideSide = sideRmsForWidth(enabled = true, width = 1.8f)
        assertTrue(
            "Expected wide side energy ($wideSide) > mono side energy ($narrowSide)",
            wideSide > narrowSide * 3f
        )
    }

    @Test
    fun `vocal clarity exciter boosts presence frequencies cleanly`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))
        val flat = processStereoSine(dsp, freqHz = 3200f, amplitude = 0.25f)

        dsp.updateEffectsState(
            AudioEffectsState(masterEnabled = true, clarityEnabled = true, clarityIntensity = 0.9f)
        )
        val clear = processStereoSine(dsp, freqHz = 3200f, amplitude = 0.25f)
        assertTrue(
            "Expected Vocal Clarity 3.2kHz RMS (${rms(clear)}) > Flat RMS (${rms(flat)})",
            rms(clear) > rms(flat) * 1.15f
        )
    }

    @Test
    fun `hardcore differs noticeably from bass boost on high transients and stays bounded`() {
        val dsp = VelvetDspAudioProcessor()

        dsp.updateEffectsState(
            AudioEffectsState(masterEnabled = true, bassBoostEnabled = true, bassIntensity = 0.8f)
        )
        val bassHigh = processStereoSine(dsp, freqHz = 6000f, amplitude = 0.45f)

        dsp.updateEffectsState(
            AudioEffectsState(masterEnabled = true, hardcoreEnabled = true, hardcoreIntensity = 0.9f, hardcoreDrive = 0.8f)
        )
        val hcHigh = processStereoSine(dsp, freqHz = 6000f, amplitude = 0.45f)

        assertTrue(
            "Expected Hardcore 6kHz RMS (${rms(hcHigh)}) to differ clearly from Bass Boost (${rms(bassHigh)})",
            rms(hcHigh) > rms(bassHigh) * 1.15f
        )

        // Combined heavy effects must not overflow Short bounds
        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                speed = 0.85f,
                pitch = 0.85f,
                eqEnabled = true,
                eqPreset = EqPreset.CLUB,
                eqBandsDb = EqPreset.CLUB.bandsDb,
                eqPreampDb = 3.0f,
                reverbEnabled = true,
                reverbMode = ReverbMode.HALL,
                reverbIntensity = 0.9f,
                bassBoostEnabled = true,
                bassIntensity = 1.0f,
                hardcoreEnabled = true,
                hardcoreIntensity = 1.0f,
                hardcoreDrive = 1.0f,
                limiterEnabled = true
            )
        )
        val heavyOut = processStereoSine(dsp, freqHz = 70f, amplitude = 0.95f)
        assertTrue(heavyOut.all { abs(it.toInt()) <= 32767 })
    }

    @Test
    fun `reverb produces decaying tail and Ambient decays longer than Room`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                reverbEnabled = true,
                reverbMode = ReverbMode.ROOM,
                reverbIntensity = 0.75f
            )
        )
        val roomTail = processImpulse(dsp, frames = 16384)
        val roomLateEnergy = roomTail.drop(12000).sumOf { abs(it.toInt()).toLong() }

        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                reverbEnabled = true,
                reverbMode = ReverbMode.AMBIENT,
                reverbIntensity = 0.75f
            )
        )
        val ambientTail = processImpulse(dsp, frames = 16384)
        val ambientLateEnergy = ambientTail.drop(12000).sumOf { abs(it.toInt()).toLong() }

        assertTrue("Expected non-zero Room tail energy, got $roomLateEnergy", roomLateEnergy > 2000)
        assertTrue(
            "Expected Ambient late tail ($ambientLateEnergy) > Room late tail ($roomLateEnergy)",
            ambientLateEnergy > roomLateEnergy
        )
    }

    @Test
    fun `lofi gently attenuates harsh high frequencies for warm vintage sound`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))
        val flatHigh = processStereoSine(dsp, freqHz = 9500f, amplitude = 0.5f)

        dsp.updateEffectsState(
            AudioEffectsState(masterEnabled = true, lofiEnabled = true, lofiIntensity = 0.9f)
        )
        val lofiHigh = processStereoSine(dsp, freqHz = 9500f, amplitude = 0.5f)

        assertTrue(
            "Expected Lo-Fi 9.5kHz RMS (${rms(lofiHigh)}) < Flat RMS (${rms(flatHigh)})",
            rms(lofiHigh) < rms(flatHigh) * 0.55f
        )
    }

    @Test
    fun `visualizer analyzer extracts real FFT energy when playing`() {
        val dsp = VelvetDspAudioProcessor()
        val analyzer = AudioVisualizerAnalyzer(dsp)
        dsp.visualizerSubscribers.incrementAndGet()
        dsp.updateEffectsState(AudioEffectsState(masterEnabled = true))

        processStereoSine(dsp, freqHz = 120f, amplitude = 0.6f, frames = 2048)
        val frame = analyzer.sampleFrame(isPlaying = true, sensitivity = 1.2f)

        assertTrue("Expected bassEnergy > 0.1, got ${frame.bassEnergy}", frame.bassEnergy > 0.1f)
        assertEquals(48, frame.spectrum.size)
        assertEquals(96, frame.waveform.size)
    }

    private fun estimateMonoFrequencyHz(stereoInterleaved: ShortArray, sampleRate: Int = 44100): Float {
        val startFrame = (stereoInterleaved.size / 4)
        val endFrame = (stereoInterleaved.size / 2) - 1
        var crossings = 0
        for (f in startFrame until endFrame) {
            val prev = stereoInterleaved[f * 2]
            val next = stereoInterleaved[(f + 1) * 2]
            if (prev <= 0 && next > 0) crossings++
        }
        val durationSec = (endFrame - startFrame).toFloat() / sampleRate
        return crossings / durationSec
    }

    @Test
    fun `pitch linked varispeed slows down duration and lowers pitch cleanly`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                speed = 0.80f,
                pitch = 0.80f,
                pitchLinkedToSpeed = true
            )
        )
        val out = processStereoSine(dsp, freqHz = 1000f, amplitude = 0.5f, frames = 4096)
        val outFrames = out.size / 2

        // 4096 input frames at 0.80x speed -> ~5120 output frames
        assertTrue("Expected ~5120 frames, got $outFrames", outFrames in 5000..5200)
        val freq = estimateMonoFrequencyHz(out)
        assertTrue("Expected ~800Hz shifted pitch, got $freq", freq in 770f..830f)
    }

    @Test
    fun `pitch linked varispeed speeds up duration and raises pitch cleanly`() {
        val dsp = VelvetDspAudioProcessor()
        dsp.updateEffectsState(
            AudioEffectsState(
                masterEnabled = true,
                speed = 1.25f,
                pitch = 1.25f,
                pitchLinkedToSpeed = true
            )
        )
        val out = processStereoSine(dsp, freqHz = 800f, amplitude = 0.5f, frames = 4096)
        val outFrames = out.size / 2

        // 4096 input frames at 1.25x speed -> ~3276 output frames
        assertTrue("Expected ~3276 frames, got $outFrames", outFrames in 3200..3350)
        val freq = estimateMonoFrequencyHz(out)
        assertTrue("Expected ~1000Hz shifted pitch, got $freq", freq in 970f..1030f)
    }

    @Test
    fun `audio processor chain routes pitch linked speed to VelvetDsp and independent pitch to Sonic`() {
        val dsp = VelvetDspAudioProcessor()
        val chain = VelvetAudioProcessorChain(dsp)
        val sonic = chain.audioProcessors[0]

        // Pitch-linked (0.85x / 0.85x) -> VelvetDsp handles varispeed, Sonic stays bypassed
        chain.applyPlaybackParameters(PlaybackParameters(0.85f, 0.85f))
        assertEquals(0.85f, dsp.activeVarispeed, 0.001f)
        assertEquals(850_000L, chain.getMediaDuration(1_000_000L))
        assertFalse(sonic.isActive)

        // Independent speed & pitch (0.85x / 1.15x) -> VelvetDsp varispeed resets to 1.0x, Sonic active
        chain.applyPlaybackParameters(PlaybackParameters(0.85f, 1.15f))
        assertEquals(1.00f, dsp.activeVarispeed, 0.001f)
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        sonic.configure(format)
        assertTrue(sonic.isActive)
    }
}
