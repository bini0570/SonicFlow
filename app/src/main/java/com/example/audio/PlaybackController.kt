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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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

    private val trackRegistry = LinkedHashMap<String, AudioTrack>()
    private var pendingEffects: AudioEffectsState = AudioEffectsState()
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromPlayer()
            if (isPlaying) startProgressPolling() else stopProgressPolling()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            val controller = mediaController ?: return
            if (controller.hasNextMediaItem()) {
                runCatching {
                    controller.seekToNextMediaItem()
                    controller.prepare()
                    controller.play()
                }
            } else {
                syncFromPlayer()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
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

    fun applyEffects(effects: AudioEffectsState) {
        pendingEffects = effects
        dspProcessor.updateEffectsState(effects)
        val speed = effects.effectiveSpeed.coerceIn(0.50f, 1.50f)
        val pitch = effects.effectivePitch.coerceIn(0.50f, 1.50f)
        mediaController?.let { controller ->
            runCatching {
                val currentParams = controller.playbackParameters
                if (kotlin.math.abs(currentParams.speed - speed) > 0.002f ||
                    kotlin.math.abs(currentParams.pitch - pitch) > 0.002f
                ) {
                    controller.playbackParameters = PlaybackParameters(speed, pitch)
                }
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
                controller.seekToDefaultPosition(index)
                controller.prepare()
                controller.play()
                syncFromPlayer()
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
            controller.stop()
            controller.clearMediaItems()
            syncFromPlayer()
        }
    }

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
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                if (controller.playbackState == Player.STATE_ENDED && controller.mediaItemCount > 0) {
                    controller.seekTo(0, 0L)
                }
                controller.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val safePos = positionMs.coerceAtLeast(0L)
            controller.seekTo(safePos)
            _playbackState.value = _playbackState.value.copy(positionMs = safePos)
        }
    }

    fun next() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            } else if (controller.mediaItemCount > 0) {
                controller.seekToDefaultPosition(0)
            }
        }
    }

    fun previous() {
        withController { controller ->
            if (controller.currentPosition > 3500L) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else if (controller.mediaItemCount > 0) {
                controller.seekToDefaultPosition(controller.mediaItemCount - 1)
            }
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

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    runCatching {
                        val dur = controller.duration.takeIf { it > 0L }
                            ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                        _playbackState.value = _playbackState.value.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = dur
                        )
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
            .setMediaMetadata(metadata)
            .setRequestMetadata(requestMetadata)
            .build()
    }
}
