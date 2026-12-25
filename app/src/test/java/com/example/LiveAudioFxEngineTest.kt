package com.example

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.audio.BandSplitMidSideVocalSeparator
import com.example.audio.LiveAudioFxProcessor
import com.example.audio.MusicalKeyDetector
import com.example.audio.VelvetAudioProcessorChain
import com.example.audio.VelvetDspAudioProcessor
import com.example.model.AudioLatencyMode
import com.example.model.DiatonicHarmonyMapper
import com.example.model.HarmonyInterval
import com.example.model.HarmonyMode
import com.example.model.LiveAudioFxState
import com.example.model.MusicalKey
import com.example.model.MusicalScale
import com.example.model.ProcessingQuality
import com.example.model.VocalSeparationQuality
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
class LiveAudioFxEngineTest {

    private val sampleRate = 44100

    private fun makeStereoBuffer(
        frames: Int,
        sampleGenerator: (frame: Int) -> Pair<Float, Float>
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val (l, r) = sampleGenerator(i)
            val sl = (l.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            val sr = (r.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            buf.putShort(sl)
            buf.putShort(sr)
        }
        buf.flip()
        return buf
    }

    private fun processBuffer(processor: LiveAudioFxProcessor, input: ByteBuffer): ShortArray {
        processor.queueInput(input)
        val out = processor.output
        val result = ShortArray(out.remaining() / 2)
        for (i in result.indices) {
            result[i] = out.short
        }
        return result
    }

    private fun rms(samples: ShortArray, start: Int = samples.size / 4): Float {
        var sum = 0.0
        var count = 0
        for (i in start until samples.size) {
            val n = samples[i] / 32768.0
            sum += n * n
            count++
        }
        return sqrt(sum / count.coerceAtLeast(1)).toFloat()
    }

    private fun buildChordSignal(
        freqsHz: List<Double>,
        durationSec: Float = 0.25f,
        sr: Int = sampleRate
    ): FloatArray {
        val n = (sr * durationSec).toInt()
        val out = FloatArray(n)
        val amp = 0.65 / freqsHz.size
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            var v = 0.0
            for (f in freqsHz) {
                v += sin(2.0 * PI * f * t) * amp
                v += sin(2.0 * PI * (f * 2.0) * t) * amp * 0.25
            }
            out[i] = v.toFloat()
        }
        return out
    }

    @Test
    fun `fast bypass passes stereo PCM transparently when FX are disabled`() {
        val processor = LiveAudioFxProcessor()
        processor.updateState(LiveAudioFxState(harmonyEnabled = false, outputVolume = 1.0f))
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        val frames = 1024
        val input = makeStereoBuffer(frames) { i ->
            val s = sin(2.0 * PI * 440.0 * i / sampleRate).toFloat() * 0.45f
            s to (-s * 0.6f)
        }
        val expected = ShortArray(frames * 2)
        val dup = input.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in expected.indices) expected[i] = dup.short

        val output = processBuffer(processor, input)
        assertEquals(expected.size, output.size)
        for (i in expected.indices) {
            assertEquals("Bypass sample mismatch at $i", expected[i], output[i])
        }
    }

    @Test
    fun `vocal separator preserves exact residual reconstruction vocal plus instrumental equals original`() {
        val sep = BandSplitMidSideVocalSeparator()
        sep.configure(sampleRate)
        val out = FloatArray(4)
        var maxErr = 0f

        for (i in 0 until 2048) {
            val vocal = sin(2.0 * PI * 520.0 * i / sampleRate).toFloat() * 0.45f
            val bass = sin(2.0 * PI * 80.0 * i / sampleRate).toFloat() * 0.35f
            val sideInst = sin(2.0 * PI * 680.0 * i / sampleRate).toFloat() * 0.30f
            val inL = vocal + bass + sideInst
            val inR = vocal + bass - sideInst
            sep.separate(inL, inR, VocalSeparationQuality.CLEAN, out)
            val errL = abs((out[0] + out[2]) - inL)
            val errR = abs((out[1] + out[3]) - inR)
            if (errL > maxErr) maxErr = errL
            if (errR > maxErr) maxErr = errR
        }
        assertTrue("Residual reconstruction error too high: $maxErr", maxErr < 1e-4f)
    }

    @Test
    fun `vocal only harmony modifies center vocal while leaving pure stereo side instrumental intact`() {
        val processor = LiveAudioFxProcessor()
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateState(
            LiveAudioFxState(
                harmonyEnabled = true,
                harmonyMode = HarmonyMode.VOCAL_ONLY,
                detectedKey = MusicalKey.C,
                detectedScale = MusicalScale.MAJOR,
                selectedIntervals = setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH),
                harmonyIntensity = 0.85f,
                harmonyVolume = 1.0f,
                vocalSeparationQuality = VocalSeparationQuality.CLEAN
            )
        )

        // Feed pure anti-phase stereo instrumental (zero center vocal)
        val sideIn = makeStereoBuffer(4096) { i ->
            val s = sin(2.0 * PI * 500.0 * i / sampleRate).toFloat() * 0.40f
            s to -s
        }
        val sideInSamples = ShortArray(4096 * 2)
        val sideDup = sideIn.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in sideInSamples.indices) sideInSamples[i] = sideDup.short
        val sideOut = processBuffer(processor, sideIn)

        var sideDiffSum = 0.0
        for (i in (sideOut.size / 2) until sideOut.size) {
            sideDiffSum += abs(sideOut[i] - sideInSamples[i]) / 32768.0
        }
        val avgSideDiff = sideDiffSum / (sideOut.size / 2)

        // Now feed center-panned vocal (L == R)
        processor.flush()
        val vocalIn = makeStereoBuffer(4096) { i ->
            val v = sin(2.0 * PI * 440.0 * i / sampleRate).toFloat() * 0.40f
            v to v
        }
        val vocalInSamples = ShortArray(4096 * 2)
        val vocalDup = vocalIn.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in vocalInSamples.indices) vocalInSamples[i] = vocalDup.short
        val vocalOut = processBuffer(processor, vocalIn)

        var vocalDiffSum = 0.0
        for (i in (vocalOut.size / 2) until vocalOut.size) {
            vocalDiffSum += abs(vocalOut[i] - vocalInSamples[i]) / 32768.0
        }
        val avgVocalDiff = vocalDiffSum / (vocalOut.size / 2)

        assertTrue(
            "Center vocal should receive substantially more harmony processing than pure side instrumental (vocalDiff=$avgVocalDiff, sideDiff=$avgSideDiff)",
            avgVocalDiff > avgSideDiff * 3.0 && avgVocalDiff > 0.02
        )
    }

    @Test
    fun `full music and both harmony modes generate audible harmony without clipping`() {
        for (mode in listOf(HarmonyMode.FULL_MUSIC, HarmonyMode.BOTH)) {
            val processor = LiveAudioFxProcessor()
            processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
            processor.flush()
            processor.updateState(
                LiveAudioFxState(
                    harmonyEnabled = true,
                    harmonyMode = mode,
                    detectedKey = MusicalKey.G,
                    detectedScale = MusicalScale.MAJOR,
                    selectedIntervals = setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH, HarmonyInterval.OCTAVE_UP),
                    harmonyIntensity = 0.75f,
                    harmonyVolume = 0.9f,
                    instrumentalHarmonyIntensity = 0.55f,
                    instrumentalHarmonyVolume = 0.7f
                )
            )

            val input = makeStereoBuffer(6144) { i ->
                val v = sin(2.0 * PI * 392.0 * i / sampleRate).toFloat() * 0.4f
                val inst = sin(2.0 * PI * 196.0 * i / sampleRate).toFloat() * 0.25f
                (v + inst) to (v - inst)
            }
            val output = processBuffer(processor, input)
            val level = rms(output)
            assertTrue("$mode output RMS should be clearly audible ($level)", level > 0.08f)
            assertTrue("$mode output RMS should remain bounded ($level)", level < 0.98f)
            val telemetry = processor.getTelemetry()
            assertTrue("$mode harmony meter should register energy", telemetry.harmonyLevel > 0.01f)
        }
    }

    @Test
    fun `live toggling and parameter changes across sequential buffers work seamlessly without restarts`() {
        val processor = LiveAudioFxProcessor()
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()

        val states = listOf(
            LiveAudioFxState(harmonyEnabled = false),
            LiveAudioFxState(harmonyEnabled = true, harmonyMode = HarmonyMode.FULL_MUSIC, detectedKey = MusicalKey.C),
            LiveAudioFxState(harmonyEnabled = true, harmonyMode = HarmonyMode.VOCAL_ONLY, detectedKey = MusicalKey.F_SHARP, detectedScale = MusicalScale.MINOR, latencyMode = AudioLatencyMode.LOW),
            LiveAudioFxState(harmonyEnabled = true, harmonyMode = HarmonyMode.BOTH, processingQuality = ProcessingQuality.HIGH),
            LiveAudioFxState(harmonyEnabled = false, latencyMode = AudioLatencyMode.STABLE, outputVolume = 1.2f),
            LiveAudioFxState(harmonyEnabled = false, outputVolume = 1.0f)
        )

        var phaseIndex = 0
        for (state in states) {
            processor.updateState(state)
            val buf = makeStereoBuffer(2048) { i ->
                val idx = phaseIndex + i
                val s = sin(2.0 * PI * 440.0 * idx / sampleRate).toFloat() * 0.4f
                s to s
            }
            phaseIndex += 2048
            val out = processBuffer(processor, buf)
            assertEquals("Output frame count must stay continuous on live switch", 2048 * 2, out.size)
            assertTrue("Audio should remain active without dropouts", rms(out, start = 0) > 0.03f)
        }
    }

    @Test
    fun `offline musical key detector accurately identifies major minor keys and tracks mid-song key changes`() {
        val processor = LiveAudioFxProcessor()
        val detector = MusicalKeyDetector(processor)

        // C Major chord: C3, E3, G3, C4, E4, G4
        val cMajor = buildChordSignal(listOf(130.81, 164.81, 196.00, 261.63, 329.63, 392.00))
        var info = detector.analyzeSamples(cMajor, sampleRate)
        repeat(3) { info = detector.analyzeSamples(cMajor, sampleRate) }
        assertTrue("Expected key detection for C Major", info.isDetected)
        assertEquals(MusicalKey.C, info.key)
        assertEquals(MusicalScale.MAJOR, info.scale)

        // Reset on song switch -> A Minor chord: A2, C3, E3, A3, C4, E4
        detector.reset()
        assertFalse(detector.analyzeFromLiveTap().isDetected)
        val aMinor = buildChordSignal(listOf(110.00, 130.81, 164.81, 220.00, 261.63, 329.63))
        repeat(4) { info = detector.analyzeSamples(aMinor, sampleRate) }
        assertTrue("Expected key detection for A Minor", info.isDetected)
        assertEquals(MusicalKey.A, info.key)
        assertEquals(MusicalScale.MINOR, info.scale)

        // Mid-song key change WITHOUT reset -> G Major chord: G2, B2, D3, G3, B3, D4
        val gMajor = buildChordSignal(listOf(98.00, 123.47, 146.83, 196.00, 246.94, 293.66))
        repeat(10) { info = detector.analyzeSamples(gMajor, sampleRate) }
        assertEquals("Should adapt to mid-song key change to G Major", MusicalKey.G, info.key)
        assertEquals(MusicalScale.MAJOR, info.scale)
    }

    @Test
    fun `audio processor chain integrates LiveAudioFxProcessor between Sonic and VelvetDsp`() {
        val dsp = VelvetDspAudioProcessor()
        val liveFx = LiveAudioFxProcessor()
        val chain = VelvetAudioProcessorChain(dsp, liveFx)
        val processors = chain.audioProcessors
        assertEquals(3, processors.size)
        assertTrue(processors[1] === liveFx)
        assertTrue(processors[2] === dsp)
    }

    @Test
    fun `diatonic harmony mapper keeps 3rds and 5ths strictly in major and minor keys`() {
        // C Major: C(60)->E(+4), D(62)->F(+3), E(64)->G(+3), F(65)->A(+4), B(59)+5th->F(+6)
        assertEquals(4f, DiatonicHarmonyMapper.diatonicShiftSemitones(60f, MusicalKey.C, MusicalScale.MAJOR, HarmonyInterval.THIRD), 0.01f)
        assertEquals(3f, DiatonicHarmonyMapper.diatonicShiftSemitones(62f, MusicalKey.C, MusicalScale.MAJOR, HarmonyInterval.THIRD), 0.01f)
        assertEquals(3f, DiatonicHarmonyMapper.diatonicShiftSemitones(64f, MusicalKey.C, MusicalScale.MAJOR, HarmonyInterval.THIRD), 0.01f)
        assertEquals(4f, DiatonicHarmonyMapper.diatonicShiftSemitones(65f, MusicalKey.C, MusicalScale.MAJOR, HarmonyInterval.THIRD), 0.01f)
        assertEquals(6f, DiatonicHarmonyMapper.diatonicShiftSemitones(59f, MusicalKey.C, MusicalScale.MAJOR, HarmonyInterval.FIFTH), 0.01f)

        // A Minor: A(69)->C(+3), C(72)->E(+4)
        assertEquals(3f, DiatonicHarmonyMapper.diatonicShiftSemitones(69f, MusicalKey.A, MusicalScale.MINOR, HarmonyInterval.THIRD), 0.01f)
        assertEquals(4f, DiatonicHarmonyMapper.diatonicShiftSemitones(72f, MusicalKey.A, MusicalScale.MINOR, HarmonyInterval.THIRD), 0.01f)
    }

    @Test
    fun `pitch tracked diatonic harmony stays clean across note transitions`() {
        val processor = LiveAudioFxProcessor()
        processor.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
        processor.updateState(
            LiveAudioFxState(
                harmonyEnabled = true,
                harmonyMode = HarmonyMode.VOCAL_ONLY,
                detectedKey = MusicalKey.C,
                detectedScale = MusicalScale.MAJOR,
                selectedIntervals = setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH),
                harmonyIntensity = 0.80f,
                harmonyVolume = 0.85f
            )
        )

        // Note 1: C4 (261.63 Hz) then Note 2: D4 (293.66 Hz)
        val c4 = makeStereoBuffer(4096) { i ->
            val v = sin(2.0 * PI * 261.63 * i / sampleRate).toFloat() * 0.45f
            v to v
        }
        val d4 = makeStereoBuffer(4096) { i ->
            val v = sin(2.0 * PI * 293.66 * i / sampleRate).toFloat() * 0.45f
            v to v
        }
        val out1 = processBuffer(processor, c4)
        val out2 = processBuffer(processor, d4)
        assertTrue("First sung note should be audible", rms(out1) > 0.10f)
        assertTrue("Second sung note should remain clean and audible", rms(out2) > 0.10f)
        assertTrue("Harmony telemetry should register activity", processor.getTelemetry().harmonyLevel > 0.01f)
    }
}
