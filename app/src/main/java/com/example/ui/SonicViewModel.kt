package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VelvetWaveApplication
import com.example.data.local.ContinueListeningState
import com.example.model.AppThemeMode
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.DspTelemetry
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.LibrarySortOption
import com.example.model.MAX_PLAYBACK_SPEED
import com.example.model.MIN_PLAYBACK_SPEED
import com.example.model.MostPlayedTrack
import com.example.model.ReverbMode
import com.example.model.UserSettings
import android.net.Uri
import com.example.audio.StudioEngine
import com.example.model.StudioUiState
import com.example.model.VisualizerFrame
import com.example.model.normalizeEqBands
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class SonicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VelvetWaveApplication
    private val musicRepository = app.musicRepository
    private val preferencesRepository = app.preferencesRepository
    private val scanner = app.localMusicScanner
    private val playbackController = app.playbackController
    private val dspProcessor = app.dspProcessor
    private val visualizerAnalyzer = app.visualizerAnalyzer
    private val studioEngine = StudioEngine(app) {
        if (playbackController.playbackState.value.isPlaying) {
            playbackController.togglePlayPause()
        }
    }
    val studioState: StateFlow<StudioUiState> = studioEngine.state

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _tracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    val tracks: StateFlow<List<AudioTrack>> = _tracks.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(LibrarySortOption.NAME)
    val sortOption: StateFlow<LibrarySortOption> = _sortOption.asStateFlow()

    val playbackState = playbackController.playbackState

    val effectsState: StateFlow<AudioEffectsState> = preferencesRepository.effectsState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AudioEffectsState()
        )

    val settings: StateFlow<UserSettings> = preferencesRepository.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSettings()
        )

    val continueListening: StateFlow<ContinueListeningState?> = preferencesRepository.continueListening
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val recentlyPlayed: StateFlow<List<AudioTrack>> = musicRepository.recentlyPlayed
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val mostPlayed: StateFlow<List<MostPlayedTrack>> = musicRepository.mostPlayed
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val recentlyAdded: StateFlow<List<AudioTrack>> = _tracks
        .combine(_hasStoragePermission) { list, _ ->
            list.sortedByDescending { it.dateAddedSec }.take(20)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredTracks: StateFlow<List<AudioTrack>> = combine(
        _tracks,
        _searchQuery,
        _sortOption
    ) { allTracks, query, sort ->
        val q = query.trim()
        val matched = if (q.isEmpty()) {
            allTracks
        } else {
            allTracks.filter { track ->
                track.title.contains(q, ignoreCase = true) ||
                    track.artist.contains(q, ignoreCase = true) ||
                    track.album.contains(q, ignoreCase = true) ||
                    track.folderName.contains(q, ignoreCase = true)
            }
        }
        sortTracks(matched, sort)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val folders: StateFlow<List<FolderGroup>> = combine(_tracks, _sortOption) { allTracks, sort ->
        allTracks
            .groupBy { it.folderPath.ifBlank { it.folderName } }
            .map { (path, groupTracks) ->
                val sorted = sortTracks(groupTracks, sort)
                FolderGroup(
                    path = path,
                    name = sorted.firstOrNull()?.folderName ?: "Music",
                    tracks = sorted,
                    artworkUriString = sorted.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val filteredFolders: StateFlow<List<FolderGroup>> = combine(folders, _searchQuery) { list, query ->
        val q = query.trim()
        if (q.isEmpty()) {
            list
        } else {
            list.filter { folder ->
                folder.name.contains(q, ignoreCase = true) ||
                    folder.tracks.any {
                        it.title.contains(q, ignoreCase = true) ||
                            it.artist.contains(q, ignoreCase = true)
                    }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val _visualizerFrame = MutableStateFlow(VisualizerFrame.EMPTY)
    val visualizerFrame: StateFlow<VisualizerFrame> = _visualizerFrame.asStateFlow()

    private val _dspTelemetry = MutableStateFlow(DspTelemetry.SILENT)
    val dspTelemetry: StateFlow<DspTelemetry> = _dspTelemetry.asStateFlow()

    private var activeVisualizerConsumers = 0
    private var visualizerJob: Job? = null
    private var scanJob: Job? = null
    private var effectsSaveJob: Job? = null
    private var localEffectsOverride: AudioEffectsState? = null
    private val _liveEffects = MutableStateFlow<AudioEffectsState?>(null)

    val uiEffectsState: StateFlow<AudioEffectsState> = combine(
        effectsState,
        _liveEffects
    ) { persisted, override ->
        override ?: persisted
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AudioEffectsState()
    )

    private val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (_hasStoragePermission.value) {
                scanLibrary()
            }
        }
    }

    init {
        playbackController.connect()

        preferencesRepository.effectsState
            .onEach { saved ->
                if (localEffectsOverride == null) {
                    app.currentEffectsState.value = saved
                    playbackController.applyEffects(saved)
                }
            }
            .launchIn(viewModelScope)

        try {
            val resolver: ContentResolver = app.contentResolver
            resolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                contentObserver
            )
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        visualizerJob?.cancel()
        scanJob?.cancel()
        try {
            app.contentResolver.unregisterContentObserver(contentObserver)
        } catch (_: Throwable) {
        }
        studioEngine.release()
        playbackController.release()
    }

    fun setVisualizerConsumerActive(active: Boolean) {
        if (active) {
            activeVisualizerConsumers++
            dspProcessor.visualizerSubscribers.incrementAndGet()
            if (activeVisualizerConsumers == 1) {
                startVisualizerTicker()
            }
        } else {
            if (activeVisualizerConsumers > 0) {
                activeVisualizerConsumers--
                val current = dspProcessor.visualizerSubscribers.decrementAndGet()
                if (current < 0) dspProcessor.visualizerSubscribers.set(0)
            }
            if (activeVisualizerConsumers == 0) {
                visualizerJob?.cancel()
                visualizerJob = null
            }
        }
    }

    private fun startVisualizerTicker() {
        visualizerJob?.cancel()
        visualizerJob = viewModelScope.launch {
            while (isActive) {
                val playing = playbackState.value.isPlaying
                _visualizerFrame.value = visualizerAnalyzer.sampleFrame(isPlaying = playing)
                _dspTelemetry.value = dspProcessor.getTelemetry()
                delay(if (playing) 30L else 80L)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        val wasGranted = _hasStoragePermission.value
        _hasStoragePermission.value = granted
        if (granted && (!wasGranted || _tracks.value.isEmpty())) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        if (!_hasStoragePermission.value) return
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = scanner.scanDeviceMusic()
                _tracks.value = scanned
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: LibrarySortOption) {
        _sortOption.value = option
    }

    fun playTrack(track: AudioTrack, sourceList: List<AudioTrack> = filteredTracks.value) {
        studioEngine.pauseIfPlaying()
        val queue = sourceList.ifEmpty { listOf(track) }
        val index = queue.indexOfFirst { it.id == track.id || it.uriString == track.uriString }
            .let { if (it >= 0) it else 0 }
        val finalQueue = if (queue.any { it.id == track.id || it.uriString == track.uriString }) {
            queue
        } else {
            listOf(track) + queue
        }
        playbackController.playTracks(finalQueue, index)
    }

    fun resumeContinueListening() {
        val saved = continueListening.value ?: return
        if (saved.trackUri.isBlank()) return
        studioEngine.pauseIfPlaying()
        val library = _tracks.value
        val existingIdx = library.indexOfFirst { it.uriString == saved.trackUri }
        if (existingIdx >= 0) {
            playbackController.playTracks(
                tracks = library,
                startIndex = existingIdx,
                startPositionMs = saved.positionMs.coerceAtLeast(0L)
            )
        } else {
            val fallbackTrack = AudioTrack(
                id = saved.trackUri.hashCode().toLong(),
                title = saved.title.ifBlank { "Unknown Track" },
                artist = saved.artist.ifBlank { "Unknown Artist" },
                album = saved.album.ifBlank { "Local Music" },
                albumId = 0L,
                durationMs = saved.durationMs,
                uriString = saved.trackUri,
                artworkUriString = saved.artworkUriString
            )
            playbackController.playTracks(
                tracks = listOf(fallbackTrack),
                startIndex = 0,
                startPositionMs = saved.positionMs.coerceAtLeast(0L)
            )
        }
    }

    fun togglePlayPause() {
        if (!playbackState.value.isPlaying) {
            studioEngine.pauseIfPlaying()
        }
        playbackController.togglePlayPause()
    }

    fun next() = playbackController.next()

    fun previous() = playbackController.previous()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun stopPlayback() = playbackController.stopPlayback()

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun clearPlaybackError() = playbackController.clearError()

    // --- Studio Editor Actions ---

    fun studioImportAudio(uri: Uri) = studioEngine.importAudio(uri)

    fun studioPlay() = studioEngine.play()

    fun studioPause() = studioEngine.pause()

    fun studioStop() = studioEngine.stop()

    fun studioSeekTo(positionMs: Long) = studioEngine.seekTo(positionMs)

    fun studioSetSpeed(speed: Float) = studioEngine.setSpeed(speed)

    fun studioSetReverb(value: Float) = studioEngine.setReverb(value)

    fun studioSetBassBoost(value: Float) = studioEngine.setBassBoost(value)

    fun studioSetDeepBass(value: Float) = studioEngine.setDeepBass(value)

    fun studioSetEcho(value: Float) = studioEngine.setEcho(value)

    fun studioResetEffects() = studioEngine.resetEffects()

    fun studioConvertAudio() = studioEngine.convertAudio()

    fun studioCancelExport() = studioEngine.cancelExport()

    fun studioSaveConvertedAudio(destinationUri: Uri) =
        studioEngine.saveConvertedAudioToUri(destinationUri)

    fun studioClearMessages() = studioEngine.clearMessages()

    // --- Unified FX Studio Controls ---

    fun setMasterEnabled(enabled: Boolean) {
        commitEffects(uiEffectsState.value.copy(masterEnabled = enabled), immediateSave = true)
    }

    fun setEqEnabled(enabled: Boolean) {
        commitEffects(uiEffectsState.value.copy(eqEnabled = enabled), immediateSave = true)
    }

    fun applyEqPreset(preset: EqPreset) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val next = if (preset == EqPreset.CUSTOM) {
            current.copy(
                masterEnabled = true,
                eqEnabled = true,
                eqPreset = EqPreset.CUSTOM
            )
        } else {
            current.copy(
                masterEnabled = true,
                eqEnabled = true,
                eqPreset = preset,
                eqBandsDb = preset.bandsDb,
                eqPreampDb = preset.preampDb
            )
        }
        commitEffects(next, immediateSave = true)
    }

    fun setEqBand(bandIndex: Int, gainDb: Float) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val mutable = normalizeEqBands(current.eqBandsDb).toMutableList()
        if (bandIndex !in mutable.indices) return
        mutable[bandIndex] = gainDb.coerceIn(-12f, 12f)
        commitEffects(
            current.copy(
                eqEnabled = true,
                eqPreset = EqPreset.CUSTOM,
                eqBandsDb = mutable
            ),
            immediateSave = false
        )
    }

    fun setBassEnabled(enabled: Boolean) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val nextIntensity = if (enabled && current.bassIntensity <= 0.01f) 0.60f else current.bassIntensity
        commitEffects(
            current.copy(
                masterEnabled = if (enabled) true else current.masterEnabled,
                bassBoostEnabled = enabled,
                bassIntensity = nextIntensity
            ),
            immediateSave = true
        )
    }

    fun setBassIntensity(intensity: Float) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val clamped = intensity.coerceIn(0f, 1f)
        val shouldEnable = clamped > 0.01f
        commitEffects(
            current.copy(
                masterEnabled = if (shouldEnable) true else current.masterEnabled,
                bassBoostEnabled = shouldEnable,
                bassIntensity = clamped
            ),
            immediateSave = false
        )
    }

    fun setReverbEnabled(enabled: Boolean) {
        val current = _liveEffects.value ?: uiEffectsState.value
        commitEffects(
            current.copy(
                masterEnabled = if (enabled) true else current.masterEnabled,
                reverbEnabled = enabled
            ),
            immediateSave = true
        )
    }

    fun setReverbMode(mode: ReverbMode) {
        val current = _liveEffects.value ?: uiEffectsState.value
        commitEffects(
            current.copy(
                masterEnabled = true,
                reverbEnabled = true,
                reverbMode = mode
            ),
            immediateSave = true
        )
    }

    fun setReverbIntensity(intensity: Float) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val clamped = intensity.coerceIn(0f, 1f)
        val shouldEnable = clamped > 0.01f
        commitEffects(
            current.copy(
                masterEnabled = if (shouldEnable) true else current.masterEnabled,
                reverbEnabled = shouldEnable,
                reverbIntensity = clamped
            ),
            immediateSave = false
        )
    }

    fun setSlowedEnabled(enabled: Boolean) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val nextSpeed = if (enabled && abs(current.speed - 1.00f) < 0.015f) {
            0.85f
        } else {
            current.speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
        }
        commitEffects(
            current.copy(
                slowedEnabled = enabled,
                speed = if (enabled) nextSpeed else 1.00f
            ),
            immediateSave = true
        )
    }

    fun setSlowedSpeed(speed: Float) {
        val current = _liveEffects.value ?: uiEffectsState.value
        val clamped = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
        commitEffects(
            current.copy(
                slowedEnabled = abs(clamped - 1.00f) >= 0.015f,
                speed = clamped
            ),
            immediateSave = false
        )
    }

    private fun commitEffects(next: AudioEffectsState, immediateSave: Boolean) {
        localEffectsOverride = next
        _liveEffects.value = next
        app.currentEffectsState.value = next
        playbackController.applyEffects(next)

        effectsSaveJob?.cancel()
        effectsSaveJob = viewModelScope.launch {
            if (!immediateSave) {
                delay(180L)
            }
            preferencesRepository.saveEffectsState(next)
            localEffectsOverride = null
            _liveEffects.value = null
        }
    }

    // --- Settings ---

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.saveUserSettings(settings.value.copy(themeMode = mode))
        }
    }

    fun setNotificationOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.saveUserSettings(
                settings.value.copy(notificationOverlayEnabled = enabled)
            )
        }
    }

    private fun sortTracks(
        tracks: List<AudioTrack>,
        option: LibrarySortOption
    ): List<AudioTrack> = when (option) {
        LibrarySortOption.NAME -> tracks.sortedBy { it.title.lowercase() }
        LibrarySortOption.ARTIST -> tracks.sortedWith(
            compareBy<AudioTrack> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
        )
        LibrarySortOption.RECENTLY_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
    }
}
