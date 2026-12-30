package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.ContinueListeningState
import com.example.data.local.MusicRepository
import com.example.data.local.PreferencesRepository
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
data class PlaybackUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentQueueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val lastErrorMessage: String? = null
)

class PlaybackController(
    private val context: Context,
    private val dspProcessor: VelvetDspAudioProcessor,
    private val musicRepository: MusicRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val trackRegistry = object : LinkedHashMap<String, AudioTrack>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AudioTrack>?): Boolean {
            return size > MAX_TRACK_REGISTRY_SIZE
        }
    }
    private val pendingActions = ArrayDeque<(MediaController) -> Unit>()
    private var pendingEffects: AudioEffectsState = AudioEffectsState()

    private var consecutiveErrorCount = 0
    private var lastSavedContinueMs = 0L

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                consecutiveErrorCount = 0
                startProgressPolling()
            } else {
                stopProgressPolling()
                persistContinueListeningNow()
            }
            syncFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                consecutiveErrorCount = 0
            }
            syncFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            val controller = mediaController ?: return
            consecutiveErrorCount++
            val failingTitle = _playbackState.value.currentTrack?.title ?: "Track"
            val canSkip = consecutiveErrorCount <= MAX_CONSECUTIVE_ERRORS &&
                controller.hasNextMediaItem() &&
                controller.mediaItemCount > 1
            if (canSkip) {
                _playbackState.value = _playbackState.value.copy(
                    lastErrorMessage = "Skipped \"$failingTitle\" (unplayable format)"
                )
                runCatching {
                    controller.seekToNextMediaItem()
                    controller.prepare()
                    controller.play()
                }
            } else {
                consecutiveErrorCount = 0
                runCatching { controller.stop() }
                syncFromPlayer(errorMessage = "Unable to play \"$failingTitle\"")
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
            val current = _playbackState.value.currentTrack
            if (current != null) {
                scope.launch(Dispatchers.IO) {
                    runCatching { musicRepository.recordTrackPlayed(current) }
                }
                persistContinueListeningNow(force = true)
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            syncFromPlayer()
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                persistContinueListeningNow()
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        runCatching {
            val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, sessionToken).buildAsync()
            controllerFuture = future
            future.addListener({
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    applyEffects(pendingEffects)
                    while (pendingActions.isNotEmpty()) {
                        val action = pendingActions.removeFirst()
                        runCatching { action(controller) }
                    }
                    syncFromPlayer()
                    if (controller.isPlaying) {
                        startProgressPolling()
                    }
                }.onFailure {
                    controllerFuture = null
                    pendingActions.clear()
                }
            }, MoreExecutors.directExecutor())
        }.onFailure {
            controllerFuture = null
        }
    }

    private inline fun withController(crossinline block: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            runCatching { block(controller) }
        } else {
            if (pendingActions.size > 24) pendingActions.removeFirst()
            pendingActions.addLast { ready -> runCatching { block(ready) } }
            connect()
        }
    }

    fun clearError() {
        if (_playbackState.value.lastErrorMessage != null) {
            _playbackState.value = _playbackState.value.copy(lastErrorMessage = null)
        }
    }

    fun applyEffects(effects: AudioEffectsState) {
        pendingEffects = effects
        dspProcessor.updateEffectsState(effects)
        val speed = effects.effectiveSpeed
        val pitch = effects.effectivePitch
        mediaController?.let { controller ->
            runCatching {
                val currentParams = controller.playbackParameters
                if (abs(currentParams.speed - speed) > 0.004f ||
                    abs(currentParams.pitch - pitch) > 0.004f
                ) {
                    controller.playbackParameters = PlaybackParameters(speed, pitch)
                }
                val dur = controller.duration.takeIf { it > 0L }
                    ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                _playbackState.value = _playbackState.value.copy(
                    positionMs = controller.currentPosition.coerceAtLeast(0L),
                    durationMs = dur
                )
            }
        }
    }

    fun playTracks(
        tracks: List<AudioTrack>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L
    ) {
        if (tracks.isEmpty()) return
        val paired = tracks.mapNotNull { t -> t.toMediaItemOrNull()?.let { t to it } }
        if (paired.isEmpty()) {
            _playbackState.value = _playbackState.value.copy(lastErrorMessage = "No valid audio tracks found")
            return
        }
        val cleanTracks = paired.map { it.first }
        val mediaItems = paired.map { it.second }
        val safeIndex = startIndex.coerceIn(0, cleanTracks.lastIndex)
        val safeStartMs = startPositionMs.coerceAtLeast(0L)

        cleanTracks.forEach { trackRegistry[it.uriString] = it }

        withController { controller ->
            consecutiveErrorCount = 0
            controller.setMediaItems(mediaItems, safeIndex, safeStartMs)
            controller.prepare()
            applyEffects(pendingEffects)
            controller.play()

            val active = cleanTracks[safeIndex]
            scope.launch(Dispatchers.IO) {
                runCatching { musicRepository.recordTrackPlayed(active) }
            }
            syncFromPlayer(errorMessage = null)
            persistContinueListeningNow(force = true)
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
                persistContinueListeningNow(force = true)
            } else {
                consecutiveErrorCount = 0
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                if (controller.playbackState == Player.STATE_ENDED && controller.mediaItemCount > 0) {
                    controller.seekTo(0, 0L)
                }
                controller.play()
            }
            syncFromPlayer(errorMessage = null)
        }
    }

    fun stopPlayback() {
        withController { controller ->
            controller.pause()
            controller.seekTo(0L)
            _playbackState.value = _playbackState.value.copy(
                isPlaying = false,
                positionMs = 0L
            )
            persistContinueListeningNow(force = true)
            syncFromPlayer(errorMessage = null)
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val safePos = positionMs.coerceAtLeast(0L)
            controller.seekTo(safePos)
            _playbackState.value = _playbackState.value.copy(positionMs = safePos)
            persistContinueListeningNow(force = true)
        }
    }

    fun next() {
        withController { controller ->
            if (controller.mediaItemCount == 0) return@withController
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            } else {
                controller.seekToDefaultPosition(0)
            }
            if (!controller.isPlaying) {
                controller.prepare()
                controller.play()
            }
            syncFromPlayer(errorMessage = null)
        }
    }

    fun previous() {
        withController { controller ->
            if (controller.mediaItemCount == 0) return@withController
            if (controller.currentPosition > 3500L) {
                controller.seekTo(0L)
                _playbackState.value = _playbackState.value.copy(positionMs = 0L)
                return@withController
            }
            if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else {
                controller.seekToDefaultPosition(controller.mediaItemCount - 1)
            }
            if (!controller.isPlaying) {
                controller.prepare()
                controller.play()
            }
            syncFromPlayer(errorMessage = null)
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncFromPlayer()
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            val nextMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            controller.repeatMode = nextMode
            syncFromPlayer()
        }
    }

    fun release() {
        persistContinueListeningNow(force = true)
        stopProgressPolling()
        pendingActions.clear()
        mediaController?.let { controller ->
            runCatching { controller.removeListener(playerListener) }
        }
        mediaController = null
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        scope.cancel()
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    runCatching {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = controller.duration.takeIf { it > 0L }
                            ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                        _playbackState.value = _playbackState.value.copy(
                            positionMs = pos,
                            durationMs = dur
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastSavedContinueMs >= 3000L) {
                            lastSavedContinueMs = now
                            persistContinueListeningNow()
                        }
                    }
                }
                delay(180L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistContinueListeningNow(force: Boolean = false) {
        val state = _playbackState.value
        val track = state.currentTrack ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastSavedContinueMs < 1500L) return
        lastSavedContinueMs = now
        val dur = state.durationMs.takeIf { it > 0L } ?: track.durationMs
        scope.launch(Dispatchers.IO) {
            try {
                preferencesRepository.saveContinueListening(
                    ContinueListeningState(
                        trackUri = track.uriString,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        artworkUriString = track.artworkUriString,
                        positionMs = state.positionMs.coerceAtLeast(0L),
                        durationMs = dur.coerceAtLeast(0L)
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }

    private fun syncFromPlayer(errorMessage: String? = _playbackState.value.lastErrorMessage) {
        val controller = mediaController ?: return
        runCatching {
            val count = controller.mediaItemCount
            val queue = buildList {
                for (i in 0 until count) {
                    val item = controller.getMediaItemAt(i)
                    val uri = item.localConfiguration?.uri?.toString() ?: item.mediaId
                    val tracked = trackRegistry[uri] ?: AudioTrack(
                        id = item.mediaId.hashCode().toLong(),
                        title = item.mediaMetadata.title?.toString() ?: "Unknown Track",
                        artist = item.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                        album = item.mediaMetadata.albumTitle?.toString() ?: "Unknown Album",
                        albumId = -1L,
                        durationMs = 0L,
                        uriString = uri,
                        artworkUriString = item.mediaMetadata.artworkUri?.toString()
                    )
                    add(tracked)
                }
            }
            val index = controller.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
            val currentTrack = queue.getOrNull(index)
            val dur = controller.duration.takeIf { it > 0L } ?: currentTrack?.durationMs ?: 0L

            val repeat = when (controller.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                else -> RepeatModeOption.OFF
            }

            _playbackState.value = PlaybackUiState(
                currentTrack = currentTrack,
                queue = queue,
                currentQueueIndex = index,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeat,
                lastErrorMessage = errorMessage
            )
        }
    }

    @OptIn(UnstableApi::class)
    private fun AudioTrack.toMediaItemOrNull(): MediaItem? {
        if (uriString.isBlank()) return null
        val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .apply {
                artworkUriString?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching { Uri.parse(raw) }.getOrNull()?.let { setArtworkUri(it) }
                }
                if (trackNumber > 0) setTrackNumber(trackNumber)
                if (durationMs > 0L) setDurationMs(durationMs)
            }
            .build()

        val requestMetadata = MediaItem.RequestMetadata.Builder()
            .setMediaUri(parsedUri)
            .build()

        return MediaItem.Builder()
            .setMediaId(uriString)
            .setUri(parsedUri)
            .apply {
                if (mimeType.isNotBlank()) setMimeType(mimeType)
            }
            .setMediaMetadata(metadata)
            .setRequestMetadata(requestMetadata)
            .build()
    }

    companion object {
        private const val MAX_CONSECUTIVE_ERRORS = 5
        private const val MAX_TRACK_REGISTRY_SIZE = 3000
    }
}
