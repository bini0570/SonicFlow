package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MusicRepository
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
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

data class PlaybackUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentQueueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF
)

class PlaybackController(
    private val context: Context,
    private val dspProcessor: VelvetDspAudioProcessor,
    private val musicRepository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var crossfadeJob: Job? = null

    private val trackRegistry = LinkedHashMap<String, AudioTrack>()
    private var pendingEffects: AudioEffectsState = AudioEffectsState()
    private var pendingAction: ((MediaController) -> Unit)? = null

    private var consecutiveErrorCount = 0
    private var crossfadeDurationSec = 0
    private var isManualCrossfading = false
    private var autoFadeOutActiveForIndex = -1

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                consecutiveErrorCount = 0
                startProgressPolling()
            } else {
                stopProgressPolling()
            }
            syncFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                consecutiveErrorCount = 0
            }
            if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                resetVolumeEnvelope()
            }
            syncFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            val controller = mediaController ?: return
            consecutiveErrorCount++
            resetVolumeEnvelope()
            if (consecutiveErrorCount <= MAX_CONSECUTIVE_ERRORS &&
                controller.hasNextMediaItem() &&
                controller.mediaItemCount > 1
            ) {
                runCatching {
                    controller.seekToNextMediaItem()
                    controller.prepare()
                    controller.play()
                }
            } else {
                consecutiveErrorCount = 0
                runCatching { controller.stop() }
                syncFromPlayer()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            autoFadeOutActiveForIndex = -1
            syncFromPlayer()
            val controller = mediaController
            if (controller != null &&
                crossfadeDurationSec > 0 &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                controller.isPlaying &&
                !isManualCrossfading
            ) {
                startFadeIn(controller, crossfadeDurationSec * 1000L)
            } else if (!isManualCrossfading && crossfadeDurationSec == 0) {
                resetVolumeEnvelope()
            }
            val current = _playbackState.value.currentTrack
            if (current != null) {
                scope.launch(Dispatchers.IO) {
                    runCatching { musicRepository.recordRecentlyPlayed(current) }
                }
            }
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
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
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                autoFadeOutActiveForIndex = -1
            }
            syncFromPlayer()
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
                    pendingAction?.let { action ->
                        pendingAction = null
                        action(controller)
                    }
                    syncFromPlayer()
                    if (controller.isPlaying) {
                        startProgressPolling()
                    }
                }.onFailure {
                    controllerFuture = null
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
            pendingAction = { readyController -> runCatching { block(readyController) } }
            connect()
        }
    }

    fun setCrossfadeDurationSec(seconds: Int) {
        crossfadeDurationSec = seconds.coerceIn(0, 12)
        if (crossfadeDurationSec == 0) {
            resetVolumeEnvelope()
        }
    }

    fun applyEffects(effects: AudioEffectsState) {
        pendingEffects = effects
        dspProcessor.updateEffectsState(effects)
        val speed = effects.effectiveSpeed.coerceIn(0.50f, 1.50f)
        val pitch = effects.effectivePitch.coerceIn(0.50f, 1.50f)
        mediaController?.let { controller ->
            runCatching {
                val currentParams = controller.playbackParameters
                if (abs(currentParams.speed - speed) > 0.002f ||
                    abs(currentParams.pitch - pitch) > 0.002f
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

    fun playTracks(tracks: List<AudioTrack>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val playList = if (shuffle) tracks.shuffled() else tracks
        val safeIndex = if (shuffle) 0 else startIndex.coerceIn(0, playList.lastIndex)

        playList.forEach { trackRegistry[it.uriString] = it }
        val mediaItems = playList.map { it.toMediaItem() }

        withController { controller ->
            consecutiveErrorCount = 0
            resetVolumeEnvelope()
            controller.shuffleModeEnabled = false
            controller.setMediaItems(mediaItems, safeIndex, 0L)
            controller.prepare()
            applyEffects(pendingEffects)
            controller.play()

            val active = playList[safeIndex]
            scope.launch(Dispatchers.IO) {
                runCatching { musicRepository.recordRecentlyPlayed(active) }
            }
            syncFromPlayer()
        }
    }

    fun playSingleTrack(track: AudioTrack) {
        playTracks(listOf(track), 0)
    }

    fun playNextInQueue(track: AudioTrack) {
        trackRegistry[track.uriString] = track
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playSingleTrack(track)
                return@withController
            }
            val insertIndex = (controller.currentMediaItemIndex + 1).coerceIn(0, controller.mediaItemCount)
            controller.addMediaItem(insertIndex, track.toMediaItem())
            syncFromPlayer()
        }
    }

    fun addToQueue(track: AudioTrack) {
        trackRegistry[track.uriString] = track
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playSingleTrack(track)
                return@withController
            }
            controller.addMediaItem(track.toMediaItem())
            syncFromPlayer()
        }
    }

    fun playQueueItemAt(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                consecutiveErrorCount = 0
                performTransition(controller) {
                    controller.seekToDefaultPosition(index)
                    controller.prepare()
                    controller.play()
                    syncFromPlayer()
                }
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                syncFromPlayer()
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { controller ->
            if (fromIndex in 0 until controller.mediaItemCount &&
                toIndex in 0 until controller.mediaItemCount &&
                fromIndex != toIndex
            ) {
                controller.moveMediaItem(fromIndex, toIndex)
                syncFromPlayer()
            }
        }
    }

    fun clearQueue() {
        withController { controller ->
            consecutiveErrorCount = 0
            resetVolumeEnvelope()
            controller.stop()
            controller.clearMediaItems()
            syncFromPlayer()
        }
    }

    fun shuffleQueue() = shuffleCurrentQueue()

    fun shuffleCurrentQueue() {
        withController { controller ->
            val count = controller.mediaItemCount
            if (count <= 1) return@withController

            val currentIdx = controller.currentMediaItemIndex
            val currentTrack = _playbackState.value.queue.getOrNull(currentIdx)
            val remaining = _playbackState.value.queue.filterIndexed { i, _ -> i != currentIdx }.shuffled()
            val reordered = if (currentTrack != null) listOf(currentTrack) + remaining else remaining

            val currentPos = controller.currentPosition.coerceAtLeast(0L)
            val wasPlaying = controller.isPlaying
            controller.setMediaItems(reordered.map { it.toMediaItem() }, 0, currentPos)
            controller.prepare()
            if (wasPlaying) controller.play()
            syncFromPlayer()
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                consecutiveErrorCount = 0
                if (crossfadeDurationSec == 0) resetVolumeEnvelope()
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                if (controller.playbackState == Player.STATE_ENDED && controller.mediaItemCount > 0) {
                    controller.seekTo(0, 0L)
                }
                controller.play()
            }
            syncFromPlayer()
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val safePos = positionMs.coerceAtLeast(0L)
            autoFadeOutActiveForIndex = -1
            if (!isManualCrossfading) {
                runCatching { controller.volume = 1.0f }
            }
            controller.seekTo(safePos)
            _playbackState.value = _playbackState.value.copy(positionMs = safePos)
        }
    }

    fun nextTrack() = next()

    fun next() {
        withController { controller ->
            if (controller.mediaItemCount == 0) return@withController
            performTransition(controller) {
                if (controller.hasNextMediaItem()) {
                    controller.seekToNextMediaItem()
                } else {
                    controller.seekToDefaultPosition(0)
                }
                syncFromPlayer()
            }
        }
    }

    fun previousTrack() = previous()

    fun previous() {
        withController { controller ->
            if (controller.mediaItemCount == 0) return@withController
            if (controller.currentPosition > 3500L) {
                autoFadeOutActiveForIndex = -1
                controller.seekTo(0L)
                _playbackState.value = _playbackState.value.copy(positionMs = 0L)
                return@withController
            }
            performTransition(controller) {
                if (controller.hasPreviousMediaItem()) {
                    controller.seekToPreviousMediaItem()
                } else {
                    controller.seekToDefaultPosition(controller.mediaItemCount - 1)
                }
                syncFromPlayer()
            }
        }
    }

    fun toggleShuffleMode() = toggleShuffle()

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
        stopProgressPolling()
        crossfadeJob?.cancel()
        crossfadeJob = null
        isManualCrossfading = false
        mediaController?.let { controller ->
            runCatching {
                controller.volume = 1.0f
                controller.removeListener(playerListener)
            }
        }
        mediaController = null
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        scope.cancel()
    }

    private fun performTransition(controller: MediaController, action: () -> Unit) {
        if (crossfadeDurationSec <= 0 || !controller.isPlaying || controller.mediaItemCount <= 1) {
            resetVolumeEnvelope()
            action()
            return
        }

        crossfadeJob?.cancel()
        isManualCrossfading = true
        autoFadeOutActiveForIndex = -1
        val fadeOutMs = (crossfadeDurationSec * 220L).coerceIn(180L, 650L)
        val fadeInMs = (crossfadeDurationSec * 420L).coerceIn(280L, 1400L)

        crossfadeJob = scope.launch {
            try {
                val startVol = runCatching { controller.volume }.getOrDefault(1.0f).coerceIn(0f, 1f)
                val outSteps = (fadeOutMs / FADE_TICK_MS).toInt().coerceAtLeast(3)
                for (step in 1..outSteps) {
                    val progress = step.toFloat() / outSteps
                    val vol = startVol * (1f - progress)
                    runCatching { controller.volume = vol.coerceIn(0f, 1f) }
                    delay(FADE_TICK_MS)
                }

                runCatching { action() }

                val inSteps = (fadeInMs / FADE_TICK_MS).toInt().coerceAtLeast(4)
                for (step in 1..inSteps) {
                    val progress = step.toFloat() / inSteps
                    runCatching { controller.volume = progress.coerceIn(0f, 1f) }
                    delay(FADE_TICK_MS)
                }
                runCatching { controller.volume = 1.0f }
            } finally {
                isManualCrossfading = false
                runCatching { controller.volume = 1.0f }
            }
        }
    }

    private fun startFadeIn(controller: MediaController, durationMs: Long) {
        crossfadeJob?.cancel()
        val safeMs = durationMs.coerceIn(300L, 6000L)
        crossfadeJob = scope.launch {
            try {
                val startVol = runCatching { controller.volume }.getOrDefault(0.15f).coerceIn(0.05f, 1f)
                val steps = (safeMs / FADE_TICK_MS).toInt().coerceAtLeast(6)
                for (step in 1..steps) {
                    if (!controller.isPlaying) break
                    val frac = step.toFloat() / steps
                    val vol = startVol + (1f - startVol) * frac
                    runCatching { controller.volume = vol.coerceIn(0f, 1f) }
                    delay(FADE_TICK_MS)
                }
                runCatching { controller.volume = 1.0f }
            } finally {
                if (!isManualCrossfading) {
                    runCatching { controller.volume = 1.0f }
                }
            }
        }
    }

    private fun resetVolumeEnvelope() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        isManualCrossfading = false
        autoFadeOutActiveForIndex = -1
        mediaController?.let { controller ->
            runCatching { controller.volume = 1.0f }
        }
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                var pollDelayMs = 180L
                if (controller != null && controller.isPlaying) {
                    runCatching {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = controller.duration.takeIf { it > 0L }
                            ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                        _playbackState.value = _playbackState.value.copy(
                            positionMs = pos,
                            durationMs = dur
                        )

                        // Optional auto-transition fade-out envelope (0 = pure gapless)
                        if (crossfadeDurationSec > 0 && !isManualCrossfading) {
                            val fadeWindowMs = crossfadeDurationSec * 1000L
                            val remainingMs = dur - pos
                            val canFadeNext = dur > fadeWindowMs * 2L &&
                                controller.repeatMode != Player.REPEAT_MODE_ONE &&
                                controller.hasNextMediaItem()
                            if (canFadeNext && remainingMs in 0L..fadeWindowMs) {
                                autoFadeOutActiveForIndex = controller.currentMediaItemIndex
                                val frac = (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0.08f, 1f)
                                controller.volume = frac
                                pollDelayMs = 60L
                            } else if (autoFadeOutActiveForIndex == controller.currentMediaItemIndex &&
                                remainingMs > fadeWindowMs + 250L
                            ) {
                                autoFadeOutActiveForIndex = -1
                                controller.volume = 1.0f
                            }
                        }
                    }
                }
                delay(pollDelayMs)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncFromPlayer() {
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
                repeatMode = repeat
            )
        }
    }

    @OptIn(UnstableApi::class)
    private fun AudioTrack.toMediaItem(): MediaItem {
        val parsedUri = Uri.parse(uriString)
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .apply {
                artworkUriString?.let { setArtworkUri(Uri.parse(it)) }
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
        private const val FADE_TICK_MS = 40L
    }
}
