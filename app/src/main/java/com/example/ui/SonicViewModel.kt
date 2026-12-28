package com.example.ui

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VelvetWaveApplication
import com.example.audio.PlaybackUiState
import com.example.model.AlbumGroup
import com.example.model.AppAccentTheme
import com.example.model.AppThemeMode
import com.example.model.ArtistGroup
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.DspTelemetry
import com.example.model.EQ_BAND_COUNT
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.model.Playlist
import com.example.model.ReverbMode
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.model.normalizeEqBands
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class IndexSearchResults(
    val query: String = "",
    val songs: List<AudioTrack> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val folders: List<FolderGroup> = emptyList()
) {
    val isEmpty: Boolean
        get() = songs.isEmpty() && artists.isEmpty() && albums.isEmpty() && playlists.isEmpty() && folders.isEmpty()
}

private data class LibrarySnapshot(
    val tracks: List<AudioTrack>,
    val artists: List<ArtistGroup>,
    val albums: List<AlbumGroup>,
    val playlists: List<Playlist>,
    val folders: List<FolderGroup>
)

class SonicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VelvetWaveApplication
    private val scanner = app.localMusicScanner
    private val repository = app.musicRepository
    private val prefs = app.preferencesRepository
    private val playback = app.playbackController
    private val dsp = app.dspProcessor
    private val analyzer = app.visualizerAnalyzer

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _rawTracks = MutableStateFlow<List<AudioTrack>>(emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(LibrarySortOption.TITLE)
    val sortOption: StateFlow<LibrarySortOption> = _sortOption.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playback.playbackState

    val playbackError: StateFlow<String?> = playback.playbackState
        .map { it.lastErrorMessage }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _effectsState = MutableStateFlow(AudioEffectsState())
    val effectsState: StateFlow<AudioEffectsState> = _effectsState.asStateFlow()

    private val _dspTelemetry = MutableStateFlow(DspTelemetry.SILENT)
    val dspTelemetry: StateFlow<DspTelemetry> = _dspTelemetry.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _visualizerFrame = MutableStateFlow(VisualizerFrame.EMPTY)
    val visualizerFrame: StateFlow<VisualizerFrame> = _visualizerFrame.asStateFlow()

    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<AudioTrack>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteUris: StateFlow<Set<String>> = prefs.favoriteUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val tracks: StateFlow<List<AudioTrack>> = combine(_rawTracks, _sortOption) { scanned, sort ->
        when (sort) {
            LibrarySortOption.TITLE -> scanned.sortedBy { it.title.lowercase() }
            LibrarySortOption.ARTIST -> scanned.sortedBy { it.artist.lowercase() }
            LibrarySortOption.DURATION -> scanned.sortedByDescending { it.durationMs }
            LibrarySortOption.RECENTLY_ADDED -> scanned.sortedByDescending { it.dateAddedSec }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<AudioTrack>> = combine(tracks, favoriteUris) { all, favs ->
        all.filter { it.uriString in favs }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalDurationMs: StateFlow<Long> = tracks
        .map { list -> list.sumOf { it.durationMs.coerceAtLeast(0L) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val albums: StateFlow<List<AlbumGroup>> = tracks.map { list ->
        list.groupBy { it.album to it.albumId }
            .map { (key, group) ->
                val sorted = group.sortedBy { it.trackNumber }
                AlbumGroup(
                    id = key.second,
                    name = key.first,
                    artist = sorted.firstOrNull()?.artist ?: "Unknown",
                    artworkUriString = sorted.firstOrNull { it.artworkUriString != null }?.artworkUriString,
                    tracks = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = tracks.map { list ->
        list.groupBy { it.artist }
            .map { (name, group) ->
                ArtistGroup(
                    name = name,
                    albumCount = group.map { it.album }.distinct().size,
                    tracks = group.sortedBy { it.title.lowercase() },
                    artworkUriString = group.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderGroup>> = tracks.map { list ->
        list.groupBy { it.folderPath.ifBlank { it.folderName } }
            .map { (path, group) ->
                FolderGroup(
                    path = path,
                    name = group.firstOrNull()?.folderName ?: "Music",
                    tracks = group.sortedBy { it.title.lowercase() },
                    artworkUriString = group.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreGroup>> = tracks.map { list ->
        list.groupBy { it.genre.ifBlank { "Unknown" } }
            .map { (name, group) ->
                GenreGroup(
                    name = name,
                    tracks = group.sortedBy { it.title.lowercase() },
                    artworkUriString = group.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val librarySnapshot = combine(tracks, artists, albums, playlists, folders) { t, ar, al, pl, f ->
        LibrarySnapshot(tracks = t, artists = ar, albums = al, playlists = pl, folders = f)
    }

    val searchResults: StateFlow<IndexSearchResults> = combine(_searchQuery, librarySnapshot) { rawQuery, snap ->
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return@combine IndexSearchResults()
        IndexSearchResults(
            query = q,
            songs = snap.tracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            },
            artists = snap.artists.filter { it.name.lowercase().contains(q) },
            albums = snap.albums.filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) },
            playlists = snap.playlists.filter { it.name.lowercase().contains(q) },
            folders = snap.folders.filter { it.name.lowercase().contains(q) || it.path.lowercase().contains(q) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IndexSearchResults())

    private var visJob: Job? = null
    private var telJob: Job? = null
    private var scanJob: Job? = null
    private val subLock = Any()
    private var visSubs = 0
    private var telSubs = 0
    private var observerRegistered = false

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (_hasPermission.value) refreshLibrary(silent = true)
        }
    }

    init {
        playback.connect()
        viewModelScope.launch {
            runCatching {
                val s = prefs.userSettings.first()
                _settings.value = s
                playback.setCrossfadeDurationSec(s.crossfadeDurationSec)
                val fx = prefs.effectsState.first()
                _effectsState.value = fx
                app.currentEffectsState.value = fx
                playback.applyEffects(fx)
            }
        }
        viewModelScope.launch {
            prefs.userSettings.collect { s ->
                _settings.value = s
                playback.setCrossfadeDurationSec(s.crossfadeDurationSec)
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        val was = _hasPermission.value
        _hasPermission.value = granted
        if (granted) {
            if (!observerRegistered) {
                runCatching {
                    app.contentResolver.registerContentObserver(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, mediaObserver
                    )
                    observerRegistered = true
                }
            }
            refreshLibrary(silent = was && _rawTracks.value.isNotEmpty())
        }
    }

    override fun onCleared() {
        visJob?.cancel()
        telJob?.cancel()
        scanJob?.cancel()
        synchronized(subLock) {
            visSubs = 0
            telSubs = 0
            dsp.visualizerSubscribers.set(0)
        }
        if (observerRegistered) {
            runCatching { app.contentResolver.unregisterContentObserver(mediaObserver) }
            observerRegistered = false
        }
        super.onCleared()
    }

    fun refreshLibrary(silent: Boolean = false) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            if (!silent) _isScanning.value = true
            val scanned = withContext(Dispatchers.IO) {
                runCatching { scanner.scanDeviceMusic() }.getOrDefault(emptyList())
            }
            if (scanned != _rawTracks.value) _rawTracks.value = scanned
            _isScanning.value = false
        }
    }

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSortOption(o: LibrarySortOption) { _sortOption.value = o }
    fun setLayoutMode(m: LibraryLayoutMode) = updateSettings { it.copy(libraryLayoutMode = m) }
    fun dismissPlaybackError() = playback.clearError()

    // Playback
    fun playList(list: List<AudioTrack>, index: Int) = playback.playTracks(list, index, false)
    fun shuffleList(list: List<AudioTrack>) = playback.playTracks(list, 0, true)
    fun playNext(track: AudioTrack) = playback.playNextInQueue(track)
    fun addToQueue(track: AudioTrack) = playback.addToQueue(track)
    fun playQueueAt(index: Int) = playback.playQueueItemAt(index)
    fun removeQueueAt(index: Int) = playback.removeFromQueue(index)
    fun moveQueue(from: Int, to: Int) = playback.moveQueueItem(from, to)
    fun shuffleQueue() = playback.shuffleQueue()
    fun clearQueue() = playback.clearQueue()
    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(ms: Long) = playback.seekTo(ms)
    fun next() = playback.nextTrack()
    fun previous() = playback.previousTrack()
    fun toggleShuffle() = playback.toggleShuffleMode()
    fun cycleRepeat() = playback.cycleRepeatMode()
    fun toggleFavorite(uri: String) { viewModelScope.launch { prefs.toggleFavorite(uri) } }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.clearRecentlyPlayed() }
        }
    }

    // Playlists
    fun createPlaylist(name: String) { viewModelScope.launch { repository.createPlaylist(name) } }
    fun renamePlaylist(id: Long, name: String) { viewModelScope.launch { repository.renamePlaylist(id, name) } }
    fun deletePlaylist(id: Long) { viewModelScope.launch { repository.deletePlaylist(id) } }
    fun addToPlaylist(id: Long, track: AudioTrack) { viewModelScope.launch { repository.addTrackToPlaylist(id, track) } }
    fun removeFromPlaylist(id: Long, idx: Int) { viewModelScope.launch { repository.removeTrackFromPlaylist(id, idx) } }
    fun moveInPlaylist(id: Long, from: Int, to: Int) { viewModelScope.launch { repository.moveTrackInPlaylist(id, from, to) } }

    // DSP Mixer
    private fun setEffects(transform: (AudioEffectsState) -> AudioEffectsState) {
        val next = transform(_effectsState.value)
        _effectsState.value = next
        app.currentEffectsState.value = next
        playback.applyEffects(next)
        viewModelScope.launch { prefs.saveEffectsState(next) }
    }

    fun applyEffectPreset(preset: AudioEffectPreset) = setEffects { cur ->
        when (preset) {
            AudioEffectPreset.NORMAL -> AudioEffectsState(limiterEnabled = cur.limiterEnabled)
            AudioEffectPreset.STUDIO -> cur.copy(
                masterEnabled = true, speed = 1f, pitch = 1f,
                eqEnabled = true, eqPreset = EqPreset.CINEMATIC, eqBandsDb = EqPreset.CINEMATIC.bandsDb, eqPreampDb = EqPreset.CINEMATIC.preampDb,
                stereoWidenerEnabled = true, stereoWidth = 1.38f, clarityEnabled = true, clarityIntensity = 0.52f,
                reverbEnabled = true, reverbMode = ReverbMode.STUDIO, reverbIntensity = 0.24f,
                lofiEnabled = false, hardcoreEnabled = false, activePreset = preset
            )
            AudioEffectPreset.BASS -> cur.copy(
                masterEnabled = true, speed = 1f, pitch = 1f,
                eqEnabled = true, eqPreset = EqPreset.BASS, eqBandsDb = EqPreset.BASS.bandsDb, eqPreampDb = EqPreset.BASS.preampDb,
                bassBoostEnabled = true, bassIntensity = 0.78f, activePreset = preset
            )
            AudioEffectPreset.VOCAL -> cur.copy(
                masterEnabled = true, speed = 1f, pitch = 1f,
                eqEnabled = true, eqPreset = EqPreset.VOCAL, eqBandsDb = EqPreset.VOCAL.bandsDb, eqPreampDb = EqPreset.VOCAL.preampDb,
                clarityEnabled = true, clarityIntensity = 0.65f, bassBoostEnabled = false, activePreset = preset
            )
            AudioEffectPreset.SLOW -> cur.copy(
                masterEnabled = true,
                speed = _settings.value.defaultSlowedSpeed.coerceIn(0.75f, 0.92f),
                pitch = _settings.value.defaultSlowedSpeed.coerceIn(0.75f, 0.92f),
                pitchLinkedToSpeed = true, reverbEnabled = true, reverbMode = ReverbMode.STUDIO, reverbIntensity = 0.50f,
                stereoWidenerEnabled = true, stereoWidth = 1.32f, activePreset = preset
            )
            AudioEffectPreset.SUPER_SLOW -> cur.copy(
                masterEnabled = true, speed = 0.70f, pitch = 0.70f, pitchLinkedToSpeed = true,
                reverbEnabled = true, reverbMode = ReverbMode.AMBIENT, reverbIntensity = 0.70f,
                stereoWidenerEnabled = true, stereoWidth = 1.50f, activePreset = preset
            )
            AudioEffectPreset.NIGHTCORE -> cur.copy(
                masterEnabled = true, speed = 1.22f, pitch = 1.22f, pitchLinkedToSpeed = true,
                eqEnabled = false, eqPreset = EqPreset.FLAT, eqBandsDb = EqPreset.FLAT.bandsDb, eqPreampDb = 0f,
                reverbEnabled = false, bassBoostEnabled = false, lofiEnabled = false, hardcoreEnabled = false, activePreset = preset
            )
            AudioEffectPreset.LOFI -> cur.copy(
                masterEnabled = true, speed = 0.90f, pitch = 0.90f, pitchLinkedToSpeed = true,
                lofiEnabled = true, lofiIntensity = 0.68f, reverbEnabled = true, reverbMode = ReverbMode.ROOM, reverbIntensity = 0.42f,
                clarityEnabled = false, hardcoreEnabled = false, activePreset = preset
            )
        }
    }

    fun setEqEnabled(on: Boolean) = setEffects { it.copy(masterEnabled = true, eqEnabled = on) }
    fun applyEqPreset(p: EqPreset) = setEffects {
        it.copy(masterEnabled = true, eqEnabled = p != EqPreset.FLAT, eqPreset = p, eqBandsDb = p.bandsDb, eqPreampDb = p.preampDb)
    }
    fun setEqBand(idx: Int, db: Float) = setEffects { cur ->
        if (idx !in 0 until EQ_BAND_COUNT) return@setEffects cur
        val b = normalizeEqBands(cur.eqBandsDb).toMutableList()
        b[idx] = db.coerceIn(-12f, 12f)
        cur.copy(masterEnabled = true, eqEnabled = true, eqPreset = EqPreset.CUSTOM, eqBandsDb = b)
    }
    fun setEqPreamp(db: Float) = setEffects { it.copy(masterEnabled = true, eqEnabled = true, eqPreampDb = db.coerceIn(-6f, 6f)) }
    fun setSpeed(s: Float) = setEffects { cur ->
        val c = s.coerceIn(0.50f, 1.50f).let { if (abs(it - 1f) < 0.015f) 1f else it }
        cur.copy(masterEnabled = true, speed = c, pitch = if (cur.pitchLinkedToSpeed) c else cur.pitch)
    }
    fun setPitch(p: Float) = setEffects { cur ->
        val c = p.coerceIn(0.50f, 1.50f).let { if (abs(it - 1f) < 0.015f) 1f else it }
        cur.copy(masterEnabled = true, pitch = c, pitchLinkedToSpeed = false)
    }
    fun setPitchLinked(linked: Boolean) = setEffects { cur ->
        cur.copy(pitchLinkedToSpeed = linked, pitch = if (linked) cur.speed else cur.pitch)
    }
    fun toggleBass() = setEffects { it.copy(masterEnabled = true, bassBoostEnabled = !it.bassBoostEnabled) }
    fun setBass(v: Float) = setEffects { it.copy(masterEnabled = true, bassBoostEnabled = true, bassIntensity = v.coerceIn(0f, 1f)) }
    fun toggleWidener() = setEffects { it.copy(masterEnabled = true, stereoWidenerEnabled = !it.stereoWidenerEnabled) }
    fun setWidth(v: Float) = setEffects { it.copy(masterEnabled = true, stereoWidenerEnabled = true, stereoWidth = v.coerceIn(0f, 2f)) }
    fun toggleClarity() = setEffects { it.copy(masterEnabled = true, clarityEnabled = !it.clarityEnabled) }
    fun setClarity(v: Float) = setEffects { it.copy(masterEnabled = true, clarityEnabled = true, clarityIntensity = v.coerceIn(0f, 1f)) }
    fun toggleReverb() = setEffects { it.copy(masterEnabled = true, reverbEnabled = !it.reverbEnabled) }
    fun setReverbMode(m: ReverbMode) = setEffects { it.copy(masterEnabled = true, reverbEnabled = true, reverbMode = m) }
    fun setReverb(v: Float) = setEffects { it.copy(masterEnabled = true, reverbEnabled = true, reverbIntensity = v.coerceIn(0f, 1f)) }
    fun toggleLofi() = setEffects { it.copy(masterEnabled = true, lofiEnabled = !it.lofiEnabled) }
    fun setLofi(v: Float) = setEffects { it.copy(masterEnabled = true, lofiEnabled = true, lofiIntensity = v.coerceIn(0f, 1f)) }
    fun toggleHardcore() = setEffects { it.copy(masterEnabled = true, hardcoreEnabled = !it.hardcoreEnabled) }
    fun setHardcore(v: Float) = setEffects { it.copy(masterEnabled = true, hardcoreEnabled = true, hardcoreIntensity = v.coerceIn(0f, 1f)) }
    fun setHardcoreDrive(v: Float) = setEffects { it.copy(masterEnabled = true, hardcoreEnabled = true, hardcoreDrive = v.coerceIn(0f, 1f)) }
    fun setLimiter(on: Boolean) = setEffects { it.copy(limiterEnabled = on) }
    fun resetEffects() = setEffects { AudioEffectsState() }

    // Settings
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        playback.setCrossfadeDurationSec(next.crossfadeDurationSec)
        viewModelScope.launch { prefs.saveUserSettings(next) }
    }
    fun setThemeMode(mode: AppThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setAccentTheme(t: AppAccentTheme) = updateSettings { it.copy(accentTheme = t) }
    fun setVisualizerStyle(s: VisualizerStyle) = updateSettings { it.copy(visualizerStyle = s) }
    fun setVisualizerBackground(b: VisualizerBackground) = updateSettings { it.copy(visualizerBackground = b) }

    // Zero-CPU-when-hidden observers (synchronized subscriber counter)
    fun registerVisualizer() {
        val shouldStart = synchronized(subLock) {
            visSubs++
            dsp.visualizerSubscribers.set(visSubs)
            visJob?.isActive != true
        }
        if (shouldStart) {
            visJob = viewModelScope.launch {
                while (isActive) {
                    val active = synchronized(subLock) { visSubs > 0 }
                    if (!active) break
                    val playing = playbackState.value.isPlaying
                    _visualizerFrame.value = analyzer.sampleFrame(playing, _settings.value.visualizerSensitivity)
                    delay(if (playing) 22L else 85L)
                }
            }
        }
    }

    fun unregisterVisualizer() {
        val shouldStop = synchronized(subLock) {
            visSubs = (visSubs - 1).coerceAtLeast(0)
            dsp.visualizerSubscribers.set(visSubs)
            visSubs == 0
        }
        if (shouldStop) {
            visJob?.cancel()
            visJob = null
            _visualizerFrame.value = VisualizerFrame.EMPTY
        }
    }

    fun registerTelemetry() {
        val shouldStart = synchronized(subLock) {
            telSubs++
            telJob?.isActive != true
        }
        if (shouldStart) {
            telJob = viewModelScope.launch {
                while (isActive) {
                    val active = synchronized(subLock) { telSubs > 0 }
                    if (!active) break
                    _dspTelemetry.value = dsp.getTelemetry()
                    delay(if (playbackState.value.isPlaying) 50L else 180L)
                }
            }
        }
    }

    fun unregisterTelemetry() {
        val shouldStop = synchronized(subLock) {
            telSubs = (telSubs - 1).coerceAtLeast(0)
            telSubs == 0
        }
        if (shouldStop) {
            telJob?.cancel()
            telJob = null
            _dspTelemetry.value = DspTelemetry.SILENT
        }
    }
}
