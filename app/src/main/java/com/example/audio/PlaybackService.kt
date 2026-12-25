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
import androidx.core.app.NotificationManagerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var overlayAwareNotificationProvider: OverlayAwareMediaNotificationProvider

    override fun onCreate() {
        super.onCreate()

        val app = application as VelvetWaveApplication
        val dspProcessor = app.dspProcessor

        val renderersFactory = object : DefaultRenderersFactory(this) {
            init {
                setEnableFloatOutput(true)
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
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
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out
                )
            }
        }

        // Local file and MediaStore/SAF content:// audio source configuration
        val localDataSourceFactory = DefaultDataSource.Factory(this)
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        val localMediaSourceFactory = DefaultMediaSourceFactory(
            localDataSourceFactory,
            extractorsFactory
        )

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(localMediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        val currentEffects = app.currentEffectsState.value
        val speed = currentEffects.effectiveSpeed
        val pitch = currentEffects.effectivePitch
        player.playbackParameters = PlaybackParameters(speed, pitch)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(VelvetMediaSessionCallback(app))
            .build()
        mediaSession = session
        addSession(session)

        val defaultProvider = DefaultMediaNotificationProvider.Builder(this)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_music_notification)
            }
        overlayAwareNotificationProvider = OverlayAwareMediaNotificationProvider(this, defaultProvider)
        setMediaNotificationProvider(overlayAwareNotificationProvider)

        serviceScope.launch {
            app.preferencesRepository.userSettings
                .map { it.notificationOverlayEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    overlayAwareNotificationProvider.overlayEnabled = enabled
                    withContext(Dispatchers.Main) {
                        val activeSession = mediaSession ?: return@withContext
                        if (!enabled && !player.playWhenReady) {
                            runCatching {
                                NotificationManagerCompat.from(this@PlaybackService)
                                    .cancel(DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID)
                            }
                        } else if (player.mediaItemCount > 0) {
                            runCatching {
                                onUpdateNotification(activeSession, player.playWhenReady)
                            }
                        }
                    }
                }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0 ||
            currentPlayer.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private class OverlayAwareMediaNotificationProvider(
        private val context: Context,
        private val delegate: DefaultMediaNotificationProvider
    ) : MediaNotification.Provider {

        @Volatile
        var overlayEnabled: Boolean = true

        override fun createNotification(
            mediaSession: MediaSession,
            customLayout: ImmutableList<CommandButton>,
            actionFactory: MediaNotification.ActionFactory,
            onNotificationChangedCallback: MediaNotification.Provider.Callback
        ): MediaNotification {
            if (overlayEnabled) {
                return delegate.createNotification(
                    mediaSession,
                    customLayout,
                    actionFactory,
                    onNotificationChangedCallback
                )
            }

            ensureSilentChannel()
            val silentNotification: Notification = NotificationCompat.Builder(context, SILENT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_music_notification)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentIntent(mediaSession.sessionActivity)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setSilent(true)
                .setShowWhen(false)
                .setOngoing(false)
                .build()

            return MediaNotification(
                DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
                silentNotification
            )
        }

        override fun handleCustomCommand(
            session: MediaSession,
            action: String,
            extras: Bundle
        ): Boolean {
            return delegate.handleCustomCommand(session, action, extras)
        }

        private fun ensureSilentChannel() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (manager.getNotificationChannel(SILENT_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        SILENT_CHANNEL_ID,
                        "Background Audio",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        setShowBadge(false)
                        setSound(null, null)
                        enableVibration(false)
                        lockscreenVisibility = Notification.VISIBILITY_SECRET
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        companion object {
            private const val SILENT_CHANNEL_ID = "sonicflow_silent_bg"
        }
    }

    private inner class VelvetMediaSessionCallback(
        private val app: VelvetWaveApplication
    ) : MediaSession.Callback {

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                val resolvedUri = item.localConfiguration?.uri
                    ?: item.requestMetadata.mediaUri
                    ?: item.mediaId.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                if (resolvedUri != null && item.localConfiguration == null) {
                    item.buildUpon().setUri(resolvedUri).build()
                } else {
                    item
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
                        val items = recent.map { track ->
                            val metadata = MediaMetadata.Builder()
                                .setTitle(track.title)
                                .setArtist(track.artist)
                                .setAlbumTitle(track.album)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                .setIsPlayable(true)
                                .setIsBrowsable(false)
                                .apply {
                                    track.artworkUriString?.let { setArtworkUri(Uri.parse(it)) }
                                    if (track.durationMs > 0L) setDurationMs(track.durationMs)
                                }
                                .build()
                            MediaItem.Builder()
                                .setMediaId(track.uriString)
                                .setUri(Uri.parse(track.uriString))
                                .apply {
                                    if (track.mimeType.isNotBlank()) setMimeType(track.mimeType)
                                }
                                .setMediaMetadata(metadata)
                                .build()
                        }
                        future.set(MediaSession.MediaItemsWithStartPosition(items, 0, 0L))
                    }
                }.onFailure { err ->
                    future.setException(err)
                }
            }
            return future
        }
    }
}
