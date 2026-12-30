package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.VelvetWaveApplication
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null

    @Volatile
    private var notificationsEnabled: Boolean = true

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val app = application as VelvetWaveApplication
        val dspProcessor = app.dspProcessor

        val renderersFactory = object : DefaultRenderersFactory(this) {
            init {
                setEnableDecoderFallback(true)
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean
            ): AudioSink {
                // Keep PCM 16-bit sink for universal OEM/Bluetooth reliability while DSP math
                // executes in 32-bit/64-bit floating-point precision inside VelvetDspAudioProcessor.
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .setAudioProcessorChain(VelvetAudioProcessorChain(dspProcessor))
                    .build()
            }

            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>
            ) {
                super.buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    true,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out
                )
            }
        }

        val localDataSourceFactory = DefaultDataSource.Factory(this)
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        val localMediaSourceFactory = DefaultMediaSourceFactory(
            localDataSourceFactory,
            extractorsFactory
        )

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 45_000, 450, 1_100)
            .setBackBuffer(8_000, true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(localMediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val currentEffects = app.currentEffectsState.value
        exoPlayer.playbackParameters = PlaybackParameters(
            currentEffects.effectiveSpeed,
            currentEffects.effectivePitch
        )
        player = exoPlayer

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(NexoraMediaSessionCallback(app))
            .build()
        mediaSession = session
        addSession(session)

        val defaultProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(MEDIA_CHANNEL_ID)
            .setChannelName(R.string.media_notification_channel_name)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_music_notification)
            }

        setMediaNotificationProvider(object : MediaNotification.Provider {
            override fun createNotification(
                mediaSession: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                return runCatching {
                    if (notificationsEnabled) {
                        defaultProvider.createNotification(
                            mediaSession,
                            customLayout,
                            actionFactory,
                            onNotificationChangedCallback
                        )
                    } else {
                        MediaNotification(MEDIA_NOTIFICATION_ID, buildMinimalNotification(sessionActivityPendingIntent))
                    }
                }.getOrElse {
                    MediaNotification(MEDIA_NOTIFICATION_ID, buildMinimalNotification(sessionActivityPendingIntent))
                }
            }

            override fun handleCustomCommand(
                session: MediaSession,
                action: String,
                extras: Bundle
            ): Boolean = runCatching { defaultProvider.handleCustomCommand(session, action, extras) }
                .getOrDefault(false)
        })

        serviceScope.launch {
            app.preferencesRepository.userSettings.collect { settings ->
                notificationsEnabled = settings.notificationOverlayEnabled
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(MEDIA_CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        MEDIA_CHANNEL_ID,
                        getString(R.string.media_notification_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    private fun buildMinimalNotification(contentIntent: PendingIntent): Notification {
        return NotificationCompat.Builder(this, MEDIA_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        runCatching {
            val currentPlayer = mediaSession?.player
            if (currentPlayer == null ||
                !currentPlayer.playWhenReady ||
                currentPlayer.mediaItemCount == 0 ||
                currentPlayer.playbackState == Player.STATE_ENDED
            ) {
                pauseAllPlayersAndStopSelf()
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        runCatching {
            mediaSession?.release()
            mediaSession = null
        }
        runCatching {
            player?.release()
            player = null
        }
        super.onDestroy()
    }

    private inner class NexoraMediaSessionCallback(
        private val app: VelvetWaveApplication
    ) : MediaSession.Callback {

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.mapNotNull { item ->
                val resolvedUri = item.localConfiguration?.uri
                    ?: item.requestMetadata.mediaUri
                    ?: item.mediaId.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                when {
                    item.localConfiguration != null -> item
                    resolvedUri != null -> item.buildUpon().setUri(resolvedUri).build()
                    else -> null
                }
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                runCatching {
                    val recent = app.musicRepository.recentlyPlayed.first()
                    if (recent.isEmpty()) {
                        future.setException(UnsupportedOperationException("No recent tracks to resume"))
                    } else {
                        val items = recent.mapNotNull { track ->
                            val uri = runCatching { Uri.parse(track.uriString) }.getOrNull() ?: return@mapNotNull null
                            val metadata = MediaMetadata.Builder()
                                .setTitle(track.title)
                                .setArtist(track.artist)
                                .setAlbumTitle(track.album)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                .setIsPlayable(true)
                                .setIsBrowsable(false)
                                .apply {
                                    track.artworkUriString?.let { raw ->
                                        runCatching { Uri.parse(raw) }.getOrNull()?.let { setArtworkUri(it) }
                                    }
                                    if (track.durationMs > 0L) setDurationMs(track.durationMs)
                                }
                                .build()
                            MediaItem.Builder()
                                .setMediaId(track.uriString)
                                .setUri(uri)
                                .apply {
                                    if (track.mimeType.isNotBlank()) setMimeType(track.mimeType)
                                }
                                .setMediaMetadata(metadata)
                                .build()
                        }
                        if (items.isEmpty()) {
                            future.setException(UnsupportedOperationException("No valid recent tracks"))
                        } else {
                            future.set(MediaSession.MediaItemsWithStartPosition(items, 0, 0L))
                        }
                    }
                }.onFailure { err ->
                    future.setException(err)
                }
            }
            return future
        }
    }

    companion object {
        private const val MEDIA_CHANNEL_ID = "nexora_playback"
        private const val MEDIA_NOTIFICATION_ID = 1001
    }
}
