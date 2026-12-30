package com.example.audio

import android.content.Context
import android.media.AudioFormat as AndroidAudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.StudioEffectsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

object StudioAudioExporter {
    private const val MAX_CODEC_STALL_ITERATIONS = 500
    private const val AAC_BIT_RATE = 192_000
    private const val AAC_MAX_INPUT_SIZE = 32 * 1024
    private val AAC_SAMPLE_RATES = intArrayOf(
        8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000
    )

    fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Imported Audio" }
            ?: "Imported Audio"
    }

    /**
     * Extracts normalized waveform peaks (0f..1f) from an imported audio URI using MediaExtractor + MediaCodec.
     */
    suspend fun extractWaveformPeaks(
        context: Context,
        uri: Uri,
        bucketCount: Int = 110
    ): Pair<Long, List<Float>> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = findAudioTrack(extractor)
            if (trackIndex < 0) return@withContext 0L to emptyList()
            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext 0L to emptyList()
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                0L
            }
            val durationMs = durationUs / 1000L

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val peaks = FloatArray(bucketCount)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 2
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else 44100
            var pcmEncoding = readPcmEncoding(format)
            var processedFrames = 0L
            val estimatedTotalFrames = ((durationUs / 1_000_000.0) * sampleRate).toLong().coerceAtLeast(1L)
            val dynamicPeaks = ArrayList<Float>(512)
            var windowMax = 0f
            var windowCount = 0
            val coarseWindow = (sampleRate / 12).coerceAtLeast(512)

            var stallIterations = 0
            while (!outputDone) {
                coroutineContext.ensureActive()
                var madeProgress = false

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val read = extractor.readSampleData(inBuf, 0)
                            if (read < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                            madeProgress = true
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        pcmEncoding = readPcmEncoding(outFmt)
                        madeProgress = true
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)

                            val isFloat = pcmEncoding == AndroidAudioFormat.ENCODING_PCM_FLOAT
                            val sampleCount = if (isFloat) {
                                outBuf.remaining() / 4
                            } else {
                                outBuf.remaining() / 2
                            }
                            val floatBuf = if (isFloat) outBuf.asFloatBuffer() else null
                            val shortBuf = if (!isFloat) outBuf.asShortBuffer() else null
                            val stride = (channels * 4).coerceAtLeast(channels)
                            var i = 0
                            while (i < sampleCount) {
                                val amp = if (floatBuf != null) {
                                    val v = floatBuf.get(i)
                                    if (v.isFinite()) abs(v) else 0f
                                } else {
                                    abs((shortBuf?.get(i) ?: 0) / 32768f)
                                }
                                if (amp > windowMax) windowMax = amp
                                windowCount += 4
                                if (durationUs > 0L) {
                                    val bucket = ((processedFrames * bucketCount) / estimatedTotalFrames)
                                        .toInt()
                                        .coerceIn(0, bucketCount - 1)
                                    if (amp > peaks[bucket]) peaks[bucket] = amp
                                    processedFrames += 4
                                }
                                if (windowCount >= coarseWindow) {
                                    dynamicPeaks.add(windowMax)
                                    windowMax = 0f
                                    windowCount = 0
                                }
                                i += stride
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
                if (madeProgress) {
                    stallIterations = 0
                } else if (++stallIterations >= MAX_CODEC_STALL_ITERATIONS) {
                    break
                }
            }

            if (durationUs <= 0L && dynamicPeaks.isNotEmpty()) {
                for (b in 0 until bucketCount) {
                    val start = (b * dynamicPeaks.size) / bucketCount
                    val end = (((b + 1) * dynamicPeaks.size) / bucketCount).coerceAtLeast(start + 1)
                        .coerceAtMost(dynamicPeaks.size)
                    var maxVal = 0f
                    for (k in start until end) {
                        if (dynamicPeaks[k] > maxVal) maxVal = dynamicPeaks[k]
                    }
                    peaks[b] = maxVal
                }
            }

            val maxPeak = peaks.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
            val normalized = peaks.map { (it / maxPeak).coerceIn(0.08f, 1.0f) }
            durationMs to normalized
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Renders the imported audio file offline with exact speed/pitch (SonicAudioProcessor)
     * and Studio DSP effects (Bass Boost, Deep Bass, Echo, Reverb, Limiter) into a cached
     * high-quality M4A (AAC-LC, 192 kbps) file ready for instant repeated downloads.
     */
    @OptIn(UnstableApi::class)
    suspend fun convertToM4a(
        context: Context,
        sourceUri: Uri,
        effects: StudioEffectsState,
        durationMsHint: Long,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val activeContext = coroutineContext
        val outputFile = File(context.cacheDir, "nexora_studio_ready_${System.currentTimeMillis()}.m4a")
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var muxerTrackIndex = -1
        var completed = false

        try {
            extractor.setDataSource(context, sourceUri, null)
            val trackIndex = findAudioTrack(extractor)
            if (trackIndex < 0) return@withContext Result.failure(IllegalArgumentException("No audio track found"))
            extractor.selectTrack(trackIndex)
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: return@withContext Result.failure(IllegalArgumentException("Unsupported format"))

            val totalDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                (durationMsHint * 1000L).coerceAtLeast(1L)
            }

            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
            } else 44100
            var channels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else 2
            var pcmEncoding = readPcmEncoding(inputFormat)
            var encodeSampleRate = pickAacSampleRate(sampleRate)

            val linkedSpeed = effects.speed.safeCoerceIn(0.40f, 1.80f, 1.00f)
            val sonic = SonicAudioProcessor().apply {
                setSpeed(linkedSpeed)
                setPitch(linkedSpeed)
            }
            val dsp = StudioDspKernel(encodeSampleRate)
            var pipelineStarted = false
            var encodedFrames = 0L
            var lastMuxerPtsUs = 0L
            var totalOutFrames = 0L
            var frameIndex = 0
            var outByteArr = ByteArray(16384)
            var lastReportedProgress = -1f
            val encBufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                val enc = encoder ?: return
                val mx = muxer ?: return
                var eosRetries = 0
                while (true) {
                    activeContext.ensureActive()
                    val outIdx = enc.dequeueOutputBuffer(encBufferInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream || ++eosRetries >= 200) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIndex = mx.addTrack(enc.outputFormat)
                                mx.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            eosRetries = 0
                            val outBuf = enc.getOutputBuffer(outIdx)
                            if (outBuf != null &&
                                encBufferInfo.size > 0 &&
                                (encBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted &&
                                muxerTrackIndex >= 0
                            ) {
                                outBuf.position(encBufferInfo.offset)
                                outBuf.limit(encBufferInfo.offset + encBufferInfo.size)
                                if (encBufferInfo.presentationTimeUs < lastMuxerPtsUs) {
                                    encBufferInfo.presentationTimeUs = lastMuxerPtsUs
                                } else {
                                    lastMuxerPtsUs = encBufferInfo.presentationTimeUs
                                }
                                mx.writeSampleData(muxerTrackIndex, outBuf, encBufferInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((encBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            fun queuePcmToEncoder(data: ByteArray, length: Int) {
                val enc = encoder ?: return
                var offset = 0
                while (offset < length) {
                    activeContext.ensureActive()
                    drainEncoder(endOfStream = false)
                    val inIdx = enc.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx) ?: break
                        inBuf.clear()
                        val remainingFrames = (length - offset) / 4
                        val maxFrames = (inBuf.remaining() / 4).coerceAtLeast(1)
                        val chunkFrames = minOf(remainingFrames, maxFrames)
                        val chunkBytes = chunkFrames * 4
                        inBuf.put(data, offset, chunkBytes)
                        val ptsUs = (encodedFrames * 1_000_000L) / encodeSampleRate
                        enc.queueInputBuffer(inIdx, 0, chunkBytes, ptsUs, 0)
                        encodedFrames += chunkFrames
                        offset += chunkBytes
                    }
                }
            }

            fun startPipeline(sr: Int, ch: Int) {
                sampleRate = sr.coerceIn(8000, 192000)
                channels = ch.coerceIn(1, 8)
                encodeSampleRate = pickAacSampleRate(sampleRate)

                sonic.setOutputSampleRateHz(encodeSampleRate)
                sonic.configure(AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
                sonic.flush()

                dsp.configure(encodeSampleRate)
                dsp.reset(effects)

                val aacFormat = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    encodeSampleRate,
                    2
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, AAC_BIT_RATE)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AAC_MAX_INPUT_SIZE)
                }
                encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also {
                    it.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    it.start()
                }
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                pipelineStarted = true
            }

            fun processAndEncode(buf: ByteBuffer) {
                val rem = buf.remaining()
                if (rem < 4) return
                buf.order(ByteOrder.LITTLE_ENDIAN)
                val frames = rem / 4
                val neededBytes = frames * 4
                if (outByteArr.size < neededBytes) {
                    outByteArr = ByteArray(neededBytes)
                }
                var writePos = 0
                for (i in 0 until frames) {
                    val lIn = buf.short / 32768.0f
                    val rIn = buf.short / 32768.0f
                    dsp.processFrame(lIn, rIn, effects, frameIndex++, snapImmediate = true)
                    val lShort = (dsp.outL * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                    val rShort = (dsp.outR * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                    outByteArr[writePos++] = (lShort.toInt() and 0xFF).toByte()
                    outByteArr[writePos++] = ((lShort.toInt() shr 8) and 0xFF).toByte()
                    outByteArr[writePos++] = (rShort.toInt() and 0xFF).toByte()
                    outByteArr[writePos++] = ((rShort.toInt() shr 8) and 0xFF).toByte()
                }
                queuePcmToEncoder(outByteArr, writePos)
                totalOutFrames += frames
            }

            fun drainSonic() {
                while (true) {
                    val out = sonic.output
                    if (!out.hasRemaining()) break
                    processAndEncode(out)
                }
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var stallIterations = 0

            while (!outputDone) {
                coroutineContext.ensureActive()
                var madeProgress = false

                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val read = extractor.readSampleData(inBuf, 0)
                            if (read < 0) {
                                decoder.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                            madeProgress = true
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val fmt = decoder.outputFormat
                        val newSr = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        } else sampleRate
                        val newCh = if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        } else channels
                        pcmEncoding = readPcmEncoding(fmt)
                        if (!pipelineStarted) {
                            startPipeline(newSr, newCh)
                        } else {
                            channels = newCh.coerceIn(1, 8)
                        }
                        madeProgress = true
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            if (!pipelineStarted) {
                                startPipeline(sampleRate, channels)
                            }
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)

                            val stereoBuf = downmixToStereo16(outBuf, channels, pcmEncoding)
                            if (sonic.isActive) {
                                sonic.queueInput(stereoBuf)
                                drainSonic()
                            } else {
                                processAndEncode(stereoBuf)
                            }

                            val p = (bufferInfo.presentationTimeUs.toFloat() / totalDurationUs.toFloat())
                                .coerceIn(0f, 0.92f)
                            if (p - lastReportedProgress >= 0.02f) {
                                lastReportedProgress = p
                                onProgress(p)
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
                if (madeProgress) {
                    stallIterations = 0
                } else if (++stallIterations >= MAX_CODEC_STALL_ITERATIONS) {
                    if (totalOutFrames == 0L) {
                        return@withContext Result.failure(IllegalStateException("Decoder timed out"))
                    }
                    break
                }
            }

            if (!pipelineStarted || totalOutFrames == 0L) {
                return@withContext Result.failure(IllegalStateException("No audio frames decoded"))
            }

            // Flush Sonic remaining samples when active
            if (sonic.isActive) {
                sonic.queueEndOfStream()
                drainSonic()
            }

            // Add reverb/echo decay tail so the ending rings out naturally
            if (effects.hasTailEffect()) {
                val tailFrames = (encodeSampleRate * 1.8).toInt()
                val tailBuf = ByteArray(4096)
                var remainingTail = tailFrames
                while (remainingTail > 0) {
                    coroutineContext.ensureActive()
                    val chunk = minOf(remainingTail, tailBuf.size / 4)
                    var writePos = 0
                    for (i in 0 until chunk) {
                        dsp.processFrame(0f, 0f, effects, frameIndex++, snapImmediate = true)
                        val lShort = (dsp.outL * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                        val rShort = (dsp.outR * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
                        tailBuf[writePos++] = (lShort.toInt() and 0xFF).toByte()
                        tailBuf[writePos++] = ((lShort.toInt() shr 8) and 0xFF).toByte()
                        tailBuf[writePos++] = (rShort.toInt() and 0xFF).toByte()
                        tailBuf[writePos++] = ((rShort.toInt() shr 8) and 0xFF).toByte()
                    }
                    queuePcmToEncoder(tailBuf, writePos)
                    remainingTail -= chunk
                }
            }

            // Signal end of stream to AAC encoder and drain remaining encoded frames
            encoder?.let { enc ->
                var queuedEos = false
                for (attempt in 0 until 200) {
                    activeContext.ensureActive()
                    drainEncoder(endOfStream = false)
                    val inIdx = enc.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val eosPtsUs = (encodedFrames * 1_000_000L) / encodeSampleRate
                        enc.queueInputBuffer(inIdx, 0, 0, eosPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        queuedEos = true
                        break
                    }
                }
                if (queuedEos) {
                    drainEncoder(endOfStream = true)
                }
            }

            if (muxerStarted) {
                muxer?.stop()
                muxerStarted = false
            }
            muxer?.release()
            muxer = null

            activeContext.ensureActive()
            if (!outputFile.exists() || outputFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Conversion produced an empty file"))
            }

            completed = true
            onProgress(1.0f)
            Result.success(outputFile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
            if (!completed) {
                runCatching { if (outputFile.exists()) outputFile.delete() }
            }
        }
    }

    /**
     * Streams a previously converted M4A file into a user-selected SAF destination URI,
     * checking for coroutine cancellation on every chunk.
     */
    suspend fun copyFileToUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Converted file is missing"))
            }
            val totalBytes = sourceFile.length().coerceAtLeast(1L)
            val destStream = runCatching {
                context.contentResolver.openOutputStream(destinationUri, "wt")
            }.getOrNull() ?: context.contentResolver.openOutputStream(destinationUri, "w")
                ?: return@withContext Result.failure(IllegalStateException("Unable to open output file"))

            destStream.use { destOut ->
                FileInputStream(sourceFile).use { srcIn ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    var lastReported = -1f
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = srcIn.read(buffer)
                        if (read < 0) break
                        if (read > 0) {
                            destOut.write(buffer, 0, read)
                            copied += read
                            val p = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            if (p - lastReported >= 0.04f) {
                                lastReported = p
                                onProgress(p)
                            }
                        }
                    }
                    destOut.flush()
                }
            }
            onProgress(1.0f)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun pickAacSampleRate(inputRate: Int): Int {
        if (AAC_SAMPLE_RATES.contains(inputRate)) return inputRate
        return if (inputRate > 48000) 48000 else AAC_SAMPLE_RATES.minByOrNull { abs(it - inputRate) } ?: 44100
    }

    private fun readPcmEncoding(format: MediaFormat): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            format.containsKey(MediaFormat.KEY_PCM_ENCODING)
        ) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AndroidAudioFormat.ENCODING_PCM_16BIT
        }
    }

    private fun downmixToStereo16(input: ByteBuffer, channels: Int, pcmEncoding: Int): ByteBuffer {
        if (pcmEncoding == AndroidAudioFormat.ENCODING_PCM_FLOAT) {
            val bytesPerFrame = (channels * 4).coerceAtLeast(4)
            val frames = input.remaining() / bytesPerFrame
            val out = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (f in 0 until frames) {
                val lF = input.float.let { if (it.isFinite()) it.coerceIn(-1f, 1f) else 0f }
                val rF = if (channels >= 2) {
                    input.float.let { if (it.isFinite()) it.coerceIn(-1f, 1f) else 0f }
                } else lF
                for (c in 2 until channels) {
                    input.float
                }
                out.putShort((lF * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                out.putShort((rF * 32767f).toInt().coerceIn(-32768, 32767).toShort())
            }
            out.flip()
            return out
        }

        if (channels == 2) {
            val copy = ByteBuffer.allocateDirect(input.remaining()).order(ByteOrder.LITTLE_ENDIAN)
            copy.put(input)
            copy.flip()
            return copy
        }
        val bytesPerFrame = (channels * 2).coerceAtLeast(2)
        val frames = input.remaining() / bytesPerFrame
        val out = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (f in 0 until frames) {
            val l = input.short
            val r = if (channels >= 2) input.short else l
            for (c in 2 until channels) {
                input.short
            }
            out.putShort(l)
            out.putShort(r)
        }
        out.flip()
        return out
    }


    private fun findAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith("audio/")) {
                return i
            }
        }
        return -1
    }
}
