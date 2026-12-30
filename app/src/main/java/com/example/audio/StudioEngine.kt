package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.model.StudioEffectsState
import com.example.model.StudioUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/**
 * Self-contained real-time audio editing player & exporter controller for Nexora Studio.
 */
@OptIn(UnstableApi::class)
class StudioEngine(
    private val context: Context,
    private val onRequestPauseMainPlayer: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val studioDsp = StudioDspProcessor()
    private val processorChain = StudioAudioProcessorChain(studioDsp)

    private var player: ExoPlayer? = null
    private var progressJob: Job? = null
    private var waveformJob: Job? = null
    private var exportJob: Job? = null
    private var convertedFile: File? = null

    private val _state = MutableStateFlow(StudioUiState())
    val state: StateFlow<StudioUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                startProgressTicker()
            } else {
                progressJob?.cancel()
            }
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: it.positionMs,
                    durationMs = player?.duration?.takeIf { d -> d > 0L && d != C.TIME_UNSET } ?: it.durationMs
                )
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                player?.seekTo(0L)
                player?.pause()
            }
            _state.update {
                it.copy(
                    positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: it.positionMs,
                    durationMs = player?.duration?.takeIf { d -> d > 0L && d != C.TIME_UNSET } ?: it.durationMs
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(isPlaying = false, errorMessage = "Unable to play audio") }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessorChain(processorChain)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
            }
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttrs, true)
            .build()
            .also { created ->
                created.addListener(listener)
                applyPlaybackParams(created, _state.value.effects)
                player = created
            }
    }

    fun importAudio(uri: Uri) {
        onRequestPauseMainPlayer()
        val displayName = StudioAudioExporter.queryDisplayName(context, uri)
        val prepareError = runCatching {
            val p = ensurePlayer()
            p.stop()
            p.setMediaItem(MediaItem.fromUri(uri))
            p.prepare()
            applyPlaybackParams(p, _state.value.effects)
        }.exceptionOrNull()

        if (prepareError != null) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isAnalyzingWaveform = false,
                    errorMessage = "Unable to open audio"
                )
            }
            return
        }

        cancelExportInternal(showStatus = false)
        clearConvertedFile()

        _state.update {
            it.copy(
                importedUriString = uri.toString(),
                songName = displayName,
                durationMs = 0L,
                positionMs = 0L,
                isPlaying = false,
                waveformPeaks = emptyList(),
                isAnalyzingWaveform = true,
                isConverting = false,
                isSaving = false,
                exportProgress = 0f,
                convertedFilePath = null,
                convertedSizeBytes = 0L,
                statusMessage = null,
                errorMessage = null
            )
        }

        waveformJob?.cancel()
        waveformJob = scope.launch {
            try {
                val (durationMs, peaks) = StudioAudioExporter.extractWaveformPeaks(context, uri)
                _state.update { current ->
                    if (current.importedUriString == uri.toString()) {
                        current.copy(
                            durationMs = if (durationMs > 0L) durationMs else current.durationMs,
                            waveformPeaks = peaks,
                            isAnalyzingWaveform = false
                        )
                    } else current
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _state.update { it.copy(isAnalyzingWaveform = false) }
            }
        }
    }

    fun play() {
        val uriStr = _state.value.importedUriString ?: return
        onRequestPauseMainPlayer()
        val playError = runCatching {
            val p = ensurePlayer()
            if (p.playbackState == Player.STATE_IDLE) {
                p.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)))
                p.prepare()
            }
            applyPlaybackParams(p, _state.value.effects)
            p.play()
        }.exceptionOrNull()
        if (playError != null) {
            _state.update { it.copy(isPlaying = false, errorMessage = "Unable to play audio") }
        }
    }

    fun pause() {
        runCatching { player?.pause() }
    }

    fun stop() {
        runCatching {
            player?.pause()
            player?.seekTo(0L)
        }
        _state.update { it.copy(isPlaying = false, positionMs = 0L) }
    }

    fun seekTo(positionMs: Long) {
        val dur = _state.value.durationMs.coerceAtLeast(0L)
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        runCatching { player?.seekTo(clamped) }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun setSpeed(speed: Float) {
        updateEffects(_state.value.effects.copy(speed = speed.coerceIn(0.40f, 1.80f)))
    }

    fun setReverb(value: Float) {
        updateEffects(_state.value.effects.copy(reverb = value.coerceIn(0f, 1f)))
    }

    fun setBassBoost(value: Float) {
        updateEffects(_state.value.effects.copy(bassBoost = value.coerceIn(0f, 1f)))
    }

    fun setDeepBass(value: Float) {
        updateEffects(_state.value.effects.copy(deepBass = value.coerceIn(0f, 1f)))
    }

    fun setEcho(value: Float) {
        updateEffects(_state.value.effects.copy(echo = value.coerceIn(0f, 1f)))
    }

    fun resetEffects() {
        updateEffects(StudioEffectsState())
    }

    private fun updateEffects(next: StudioEffectsState) {
        val prev = _state.value.effects
        val audioChanged = !hasSameAudioSettings(prev, next)
        studioDsp.updateEffects(next)
        player?.let { applyPlaybackParams(it, next) }
        if (audioChanged) {
            if (_state.value.isConverting) {
                cancelExportInternal(showStatus = false)
            }
            clearConvertedFile()
        }
        _state.update { current ->
            if (audioChanged) {
                current.copy(
                    effects = next,
                    isConverting = false,
                    exportProgress = if (current.isSaving) current.exportProgress else 0f,
                    convertedFilePath = null,
                    convertedSizeBytes = 0L
                )
            } else {
                current.copy(effects = next)
            }
        }
    }

    private fun applyPlaybackParams(exo: ExoPlayer, effects: StudioEffectsState) {
        studioDsp.updateEffects(effects)
        val speed = effects.speed.safeCoerceIn(0.40f, 1.80f, 1.00f)
        val params = PlaybackParameters(speed, speed)
        runCatching { exo.playbackParameters = params }
    }

    fun convertAudio() {
        val snapshot = _state.value
        val srcStr = snapshot.importedUriString ?: return
        if (snapshot.isExporting) return

        exportJob?.cancel()
        clearConvertedFile()

        exportJob = scope.launch {
            _state.update {
                it.copy(
                    isConverting = true,
                    isSaving = false,
                    exportProgress = 0f,
                    convertedFilePath = null,
                    convertedSizeBytes = 0L,
                    statusMessage = null,
                    errorMessage = null
                )
            }
            val result = StudioAudioExporter.convertToM4a(
                context = context,
                sourceUri = Uri.parse(srcStr),
                effects = snapshot.effects,
                durationMsHint = snapshot.durationMs,
                onProgress = { progress ->
                    _state.update {
                        if (it.isConverting) it.copy(exportProgress = progress) else it
                    }
                }
            )
            result.fold(
                onSuccess = { outputFile ->
                    if (!isActive) {
                        runCatching { outputFile.delete() }
                        return@launch
                    }
                    val current = _state.value
                    val stillMatches = current.importedUriString == srcStr &&
                        hasSameAudioSettings(current.effects, snapshot.effects)
                    if (!stillMatches) {
                        runCatching { outputFile.delete() }
                        _state.update {
                            it.copy(
                                isConverting = false,
                                exportProgress = 0f,
                                convertedFilePath = null,
                                convertedSizeBytes = 0L
                            )
                        }
                        return@launch
                    }
                    convertedFile = outputFile
                    _state.update {
                        it.copy(
                            isConverting = false,
                            exportProgress = 1f,
                            convertedFilePath = outputFile.absolutePath,
                            convertedSizeBytes = outputFile.length(),
                            statusMessage = "Ready to download"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _state.update {
                        it.copy(
                            isConverting = false,
                            exportProgress = 0f,
                            errorMessage = err.message ?: "Conversion failed"
                        )
                    }
                }
            )
        }
    }

    fun cancelExport() {
        cancelExportInternal(showStatus = true)
    }

    private fun cancelExportInternal(showStatus: Boolean) {
        val current = _state.value
        val wasSaving = current.isSaving
        val hadActive = current.isExporting || exportJob?.isActive == true
        exportJob?.cancel()
        exportJob = null
        if (hadActive) {
            _state.update {
                it.copy(
                    isConverting = false,
                    isSaving = false,
                    exportProgress = 0f,
                    statusMessage = if (showStatus) {
                        if (wasSaving) "Download canceled" else "Conversion canceled"
                    } else {
                        it.statusMessage
                    }
                )
            }
        }
    }

    fun saveConvertedAudioToUri(destinationUri: Uri) {
        val snapshot = _state.value
        if (snapshot.isExporting) return
        val file = convertedFile?.takeIf { it.exists() && it.length() > 0L }
        if (file == null) {
            clearConvertedFile()
            _state.update {
                it.copy(
                    convertedFilePath = null,
                    convertedSizeBytes = 0L,
                    errorMessage = "Please convert audio first"
                )
            }
            return
        }

        exportJob?.cancel()
        exportJob = scope.launch {
            _state.update {
                it.copy(
                    isSaving = true,
                    isConverting = false,
                    exportProgress = 0f,
                    statusMessage = null,
                    errorMessage = null
                )
            }
            val result = StudioAudioExporter.copyFileToUri(
                context = context,
                sourceFile = file,
                destinationUri = destinationUri,
                onProgress = { progress ->
                    _state.update {
                        if (it.isSaving) it.copy(exportProgress = progress) else it
                    }
                }
            )
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            exportProgress = 1f,
                            statusMessage = "Downloaded"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _state.update {
                        it.copy(
                            isSaving = false,
                            exportProgress = 0f,
                            errorMessage = err.message ?: "Download failed"
                        )
                    }
                }
            )
        }
    }

    private fun clearConvertedFile() {
        val stale = convertedFile
        convertedFile = null
        if (stale != null) {
            runCatching { if (stale.exists()) stale.delete() }
        }
    }

    private fun hasSameAudioSettings(a: StudioEffectsState, b: StudioEffectsState): Boolean =
        abs(a.speed - b.speed) < 0.001f &&
            abs(a.reverb - b.reverb) < 0.001f &&
            abs(a.bassBoost - b.bassBoost) < 0.001f &&
            abs(a.deepBass - b.deepBass) < 0.001f &&
            abs(a.echo - b.echo) < 0.001f

    fun clearMessages() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun pauseIfPlaying() {
        if (player?.isPlaying == true) {
            player?.pause()
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val p = player
                if (p != null) {
                    val dur = p.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: _state.value.durationMs
                    _state.update {
                        it.copy(
                            positionMs = p.currentPosition.coerceAtLeast(0L),
                            durationMs = dur,
                            isPlaying = p.isPlaying
                        )
                    }
                }
                delay(60L)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        waveformJob?.cancel()
        exportJob?.cancel()
        clearConvertedFile()
        scope.cancel()
        runCatching {
            player?.removeListener(listener)
            player?.release()
        }
        player = null
    }
}
