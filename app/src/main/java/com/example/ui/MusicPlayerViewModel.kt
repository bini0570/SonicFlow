package com.example.ui

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VelvetWaveApplication
import com.example.audio.PlaybackUiState
import com.example.model.AlbumGroup
import com.example.model.AppAccentTheme
import com.example.model.ArtistGroup
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.AudioLatencyMode
import com.example.model.AudioTrack
import com.example.model.DetectedKeyInfo
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.HarmonyMode
import com.example.model.HarmonyVoicingPreset
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.data.remote.OnlineLyricsResult
import com.example.model.LiveAudioFxState
import com.example.model.LiveFxTelemetry
import com.example.model.LrcParser
import com.example.model.LyricsLookupStatus
import com.example.model.LyricsUiState
import com.example.model.Playlist
import com.example.model.ProcessingQuality
import com.example.model.ReverbMode
import com.example.model.TrackLyrics
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.model.VocalSeparationQuality
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class SearchResults(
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

@OptIn(ExperimentalCoroutinesApi::class)
class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VelvetWaveApplication
    private val scanner = app.localMusicScanner
    private val repository = app.musicRepository
    private val onlineLyrics = app.onlineLyricsRepository
    private val connectivity = app.networkConnectivityMonitor
    private val prefs = app.preferencesRepository
    private val playback = app.playbackController
    private val dsp = app.dspProcessor
    private val liveFx = app.liveAudioFxProcessor
    private val keyDetector = app.musicalKeyDetector
    private val analyzer = app.visualizerAnalyzer

    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _rawTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _importedTracks = MutableStateFlow<List<AudioTrack>>(emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(LibrarySortOption.TITLE)
    val sortOption: StateFlow<LibrarySortOption> = _sortOption.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playback.playbackState

    private val _effectsState = MutableStateFlow(AudioEffectsState())
    val effectsState: StateFlow<AudioEffectsState> = _effectsState.asStateFlow()

    private val _liveFxState = MutableStateFlow(LiveAudioFxState())
    val liveFxState: StateFlow<LiveAudioFxState> = _liveFxState.asStateFlow()

    private val _detectedKeyInfo = MutableStateFlow(DetectedKeyInfo())
    val detectedKeyInfo: StateFlow<DetectedKeyInfo> = _detectedKeyInfo.asStateFlow()

    private val _liveFxTelemetry = MutableStateFlow(LiveFxTelemetry.EMPTY)
    val liveFxTelemetry: StateFlow<LiveFxTelemetry> = _liveFxTelemetry.asStateFlow()

    private val _userSettings = MutableStateFlow(UserSettings())
    val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    private val _visualizerFrame = MutableStateFlow(VisualizerFrame.EMPTY)
    val visualizerFrame: StateFlow<VisualizerFrame> = _visualizerFrame.asStateFlow()

    val playlists: StateFlow<List<Playlist>> = repository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentlyPlayed: StateFlow<List<AudioTrack>> = repository.recentlyPlayed.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteUris: StateFlow<Set<String>> = prefs.favoriteUris.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val libraryTracks: StateFlow<List<AudioTrack>> = combine(
        _rawTracks,
        _importedTracks,
        _sortOption
    ) { scanned, imported, sort ->
        val merged = (imported + scanned).distinctBy { it.uriString }
        when (sort) {
            LibrarySortOption.TITLE -> merged.sortedBy { it.title.lowercase() }
            LibrarySortOption.ARTIST -> merged.sortedBy { it.artist.lowercase() }
            LibrarySortOption.DURATION -> merged.sortedByDescending { it.durationMs }
            LibrarySortOption.RECENTLY_ADDED -> merged.sortedByDescending { it.dateAddedSec }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<AudioTrack>> = combine(_rawTracks, _importedTracks) { scanned, imported ->
        (imported + scanned)
            .distinctBy { it.uriString }
            .sortedByDescending { it.dateAddedSec }
            .take(15)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> = libraryTracks.map { tracks ->
        tracks.groupBy { it.album to it.albumId }
            .map { (key, albumTracks) ->
                val sorted = albumTracks.sortedBy { it.trackNumber }
                AlbumGroup(
                    id = key.second,
                    name = key.first,
                    artist = sorted.firstOrNull()?.artist ?: "Unknown Artist",
                    artworkUriString = sorted.firstOrNull { it.artworkUriString != null }?.artworkUriString,
                    tracks = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = libraryTracks.map { tracks ->
        tracks.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                ArtistGroup(
                    name = artistName,
                    albumCount = artistTracks.map { it.album }.distinct().size,
                    tracks = artistTracks.sortedBy { it.title.lowercase() },
                    artworkUriString = artistTracks.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderGroup>> = libraryTracks.map { tracks ->
        tracks.groupBy { it.folderPath.ifBlank { it.folderName } }
            .map { (path, folderTracks) ->
                FolderGroup(
                    path = path,
                    name = folderTracks.firstOrNull()?.folderName ?: "Music",
                    tracks = folderTracks.sortedBy { it.title.lowercase() },
                    artworkUriString = folderTracks.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreGroup>> = libraryTracks.map { tracks ->
        tracks.groupBy { it.genre.ifBlank { "Unknown" } }
            .map { (genreName, genreTracks) ->
                GenreGroup(
                    name = genreName,
                    tracks = genreTracks.sortedBy { it.title.lowercase() },
                    artworkUriString = genreTracks.firstOrNull { it.artworkUriString != null }?.artworkUriString
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<SearchResults> = combine(
        _searchQuery,
        libraryTracks,
        artists,
        albums,
        playlists,
        folders
    ) { arr ->
        val query = arr[0] as String
        @Suppress("UNCHECKED_CAST")
        val tracks = arr[1] as List<AudioTrack>
        @Suppress("UNCHECKED_CAST")
        val allArtists = arr[2] as List<ArtistGroup>
        @Suppress("UNCHECKED_CAST")
        val allAlbums = arr[3] as List<AlbumGroup>
        @Suppress("UNCHECKED_CAST")
        val allPlaylists = arr[4] as List<Playlist>
        @Suppress("UNCHECKED_CAST")
        val allFolders = arr[5] as List<FolderGroup>

        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            SearchResults()
        } else {
            SearchResults(
                query = query,
                songs = tracks.filter {
                    it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q)
                },
                artists = allArtists.filter { it.name.lowercase().contains(q) },
                albums = allAlbums.filter {
                    it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
                },
                playlists = allPlaylists.filter { it.name.lowercase().contains(q) },
                folders = allFolders.filter {
                    it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
                }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResults())

    private val _sidecarLyricsCache = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _lyricsLookupStates = MutableStateFlow<Map<String, LyricsLookupStatus>>(emptyMap())
    private val _lyricsSourceLabels = MutableStateFlow<Map<String, String>>(emptyMap())
    private val attemptedOnlineUris = mutableSetOf<String>()

    val currentLyrics: StateFlow<TrackLyrics?> = playbackState
        .map { it.currentTrack }
        .distinctUntilChanged { old, new -> old?.uriString == new?.uriString }
        .flatMapLatest { track ->
            if (track == null) {
                flowOf(null)
            } else {
                combine(
                    repository.observeTrackLyrics(track.uriString),
                    _sidecarLyricsCache,
                    _userSettings
                ) { savedEntity, sidecarMap, settings ->
                    if (savedEntity != null) {
                        LrcParser.parse(
                            trackUri = track.uriString,
                            rawText = savedEntity.rawLyrics,
                            offsetMs = savedEntity.offsetMs,
                            isSavedOffline = true
                        )
                    } else {
                        val sidecar = sidecarMap[track.uriString]
                        if (!sidecar.isNullOrBlank()) {
                            LrcParser.parse(
                                trackUri = track.uriString,
                                rawText = sidecar,
                                offsetMs = settings.defaultLyricsOffsetMs,
                                isSavedOffline = true
                            )
                        } else {
                            TrackLyrics(
                                trackUri = track.uriString,
                                rawText = "",
                                lines = emptyList(),
                                isSynced = false,
                                offsetMs = settings.defaultLyricsOffsetMs,
                                isSavedOffline = false
                            )
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lyricsUiState: StateFlow<LyricsUiState> = combine(
        playbackState.map { it.currentTrack }.distinctUntilChanged { old, new -> old?.uriString == new?.uriString },
        currentLyrics,
        _lyricsLookupStates,
        _lyricsSourceLabels,
        connectivity.isOnline
    ) { track, lyrics, lookupMap, sourceMap, isOnline ->
        if (track == null) {
            LyricsUiState(isOnline = isOnline)
        } else {
            val hasLines = lyrics != null && lyrics.lines.isNotEmpty()
            val status = when {
                lookupMap[track.uriString] == LyricsLookupStatus.FETCHING_ONLINE -> LyricsLookupStatus.FETCHING_ONLINE
                hasLines -> LyricsLookupStatus.LOADED
                else -> lookupMap[track.uriString] ?: if (isOnline) LyricsLookupStatus.IDLE else LyricsLookupStatus.OFFLINE_UNAVAILABLE
            }
            val sourceLabel = sourceMap[track.uriString] ?: when {
                hasLines && lyrics?.isSynced == true -> "Synced Lyrics"
                hasLines -> "Lyrics"
                else -> null
            }
            LyricsUiState(
                trackUri = track.uriString,
                trackTitle = track.title,
                trackArtist = track.artist,
                lyrics = lyrics,
                isLoading = status == LyricsLookupStatus.FETCHING_ONLINE,
                isOnline = isOnline,
                status = status,
                sourceLabel = sourceLabel
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsUiState())

    private var visualizerJob: Job? = null
    private var liveFxTelemetryJob: Job? = null
    private var keyDetectionJob: Job? = null
    private var scanJob: Job? = null
    private var silentSyncJob: Job? = null
    private var lyricsFetchJob: Job? = null
    private var activeVisualizerCount = 0
    private var activeLiveFxUiCount = 0
    private var mediaObserverRegistered = false

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            onChange(selfChange, null)
        }

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            if (_hasAudioPermission.value) {
                silentRefreshLibrary(uri)
            }
        }
    }

    init {
        playback.connect()
        viewModelScope.launch {
            runCatching {
                val initialSettings = prefs.userSettings.first()
                _userSettings.value = initialSettings
                val initialEffects = prefs.effectsState.first()
                _effectsState.value = initialEffects
                app.currentEffectsState.value = initialEffects
                playback.applyEffects(initialEffects)

                val initialLiveFx = prefs.liveFxState.first()
                _liveFxState.value = initialLiveFx
                app.currentLiveFxState.value = initialLiveFx
                liveFx.updateState(initialLiveFx)
            }
        }
        viewModelScope.launch {
            prefs.userSettings.collect { _userSettings.value = it }
        }
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChanged { old, new -> old?.uriString == new?.uriString }
                .collect { track ->
                    // Reset offline musical key estimator whenever a new song starts
                    keyDetector.reset()
                    _detectedKeyInfo.value = DetectedKeyInfo()
                    if (track != null) {
                        resolveLyricsForTrack(track)
                    }
                }
        }
        // Automatically fetch lyrics when internet reconnects for the active track
        viewModelScope.launch {
            connectivity.isOnline
                .collect { online ->
                    if (online) {
                        val track = playbackState.value.currentTrack ?: return@collect
                        val existing = repository.getTrackLyrics(track.uriString)
                        val sidecar = _sidecarLyricsCache.value[track.uriString]
                        val status = _lyricsLookupStates.value[track.uriString]
                        if (existing == null && sidecar.isNullOrBlank() &&
                            (status == null ||
                                status == LyricsLookupStatus.IDLE ||
                                status == LyricsLookupStatus.OFFLINE_UNAVAILABLE ||
                                status == LyricsLookupStatus.ERROR)
                        ) {
                            fetchOnlineLyricsForTrack(track, forceRetry = true)
                        }
                    }
                }
        }
        // Automatically analyze playing audio offline for Musical Key Detection (tracks key changes too)
        viewModelScope.launch {
            playbackState
                .map { it.isPlaying }
                .distinctUntilChanged()
                .collect { playing ->
                    if (playing) {
                        startKeyDetectionLoop()
                    } else {
                        stopKeyDetectionLoop()
                    }
                }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        val wasGranted = _hasAudioPermission.value
        _hasAudioPermission.value = granted
        if (granted) {
            registerMediaObserverIfNeeded()
            if (!wasGranted || _rawTracks.value.isEmpty()) {
                refreshLibrary()
            } else {
                silentRefreshLibrary()
            }
        }
    }

    private fun registerMediaObserverIfNeeded() {
        if (mediaObserverRegistered) return
        runCatching {
            app.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
            MediaStore.Files.getContentUri("external")?.let { filesUri ->
                app.contentResolver.registerContentObserver(
                    filesUri,
                    true,
                    mediaObserver
                )
            }
            mediaObserverRegistered = true
        }
    }

    override fun onCleared() {
        stopKeyDetectionLoop()
        liveFxTelemetryJob?.cancel()
        silentSyncJob?.cancel()
        if (mediaObserverRegistered) {
            runCatching { app.contentResolver.unregisterContentObserver(mediaObserver) }
            mediaObserverRegistered = false
        }
        super.onCleared()
    }

    fun refreshLibrary() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _isScanning.value = true
            val scanned = runCatching { scanner.scanDeviceMusic() }.getOrDefault(emptyList())
            _rawTracks.value = scanned
            _isScanning.value = false
        }
    }

    fun silentRefreshLibrary(changedUri: Uri? = null) {
        if (changedUri != null && changedUri.toString().contains("/audio/media/")) {
            viewModelScope.launch {
                val single = runCatching { scanner.scanSingleAudioUri(changedUri) }.getOrNull()
                if (single != null) {
                    val current = _rawTracks.value
                    val updated = current.filterNot { it.uriString == single.uriString } + single
                    if (updated != current) {
                        _rawTracks.value = updated
                    }
                }
            }
        }
        silentSyncJob?.cancel()
        silentSyncJob = viewModelScope.launch {
            delay(120L)
            val scanned = runCatching { scanner.scanDeviceMusic() }.getOrNull() ?: return@launch
            if (scanned != _rawTracks.value) {
                _rawTracks.value = scanned
            }
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val track = scanner.extractTrackFromUri(uri) ?: return@launch
            _importedTracks.value = (_importedTracks.value + track).distinctBy { it.uriString }
            playback.playSingleTrack(track)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOption(option: LibrarySortOption) {
        _sortOption.value = option
    }

    fun setLibraryLayoutMode(mode: LibraryLayoutMode) {
        updateSettings { it.copy(libraryLayoutMode = mode) }
    }

    // Playback actions
    fun playTrackInList(tracks: List<AudioTrack>, index: Int) {
        playback.playTracks(tracks, index, shuffle = false)
    }

    fun shuffleTracks(tracks: List<AudioTrack>) {
        playback.playTracks(tracks, 0, shuffle = true)
    }

    fun playNext(track: AudioTrack) = playback.playNextInQueue(track)
    fun addToQueue(track: AudioTrack) = playback.addToQueue(track)
    fun playQueueItem(index: Int) = playback.playQueueItemAt(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = playback.moveQueueItem(from, to)
    fun clearQueue() = playback.clearQueue()
    fun shuffleQueue() = playback.shuffleCurrentQueue()
    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)
    fun nextTrack() = playback.next()
    fun previousTrack() = playback.previous()
    fun toggleShuffleMode() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun toggleFavorite(uriString: String) {
        viewModelScope.launch { prefs.toggleFavorite(uriString) }
    }

    // Lyrics
    private suspend fun resolveLyricsForTrack(track: AudioTrack) {
        val saved = repository.getTrackLyrics(track.uriString)
        if (saved != null && saved.rawLyrics.isNotBlank()) {
            _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.LOADED)
            return
        }
        if (track.uriString !in _sidecarLyricsCache.value) {
            val sidecar = scanner.findSidecarLrcLyrics(track)
            if (!sidecar.isNullOrBlank()) {
                _sidecarLyricsCache.value = _sidecarLyricsCache.value + (track.uriString to sidecar)
                _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.LOADED)
                _lyricsSourceLabels.value = _lyricsSourceLabels.value + (track.uriString to "Local LRC")
                return
            }
        } else if (!_sidecarLyricsCache.value[track.uriString].isNullOrBlank()) {
            _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.LOADED)
            return
        }
        fetchOnlineLyricsForTrack(track, forceRetry = false)
    }

    fun retryOnlineLyrics(force: Boolean = true) {
        val track = playbackState.value.currentTrack ?: return
        fetchOnlineLyricsForTrack(track, forceRetry = force)
    }

    private fun fetchOnlineLyricsForTrack(track: AudioTrack, forceRetry: Boolean) {
        if (!forceRetry && track.uriString in attemptedOnlineUris) {
            return
        }
        if (!connectivity.isCurrentlyOnline()) {
            _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.OFFLINE_UNAVAILABLE)
            return
        }
        attemptedOnlineUris.add(track.uriString)
        lyricsFetchJob?.cancel()
        lyricsFetchJob = viewModelScope.launch {
            _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.FETCHING_ONLINE)
            try {
                val result = onlineLyrics.fetchAndCacheLyrics(
                    track = track,
                    defaultOffsetMs = _userSettings.value.defaultLyricsOffsetMs
                )
                when (result) {
                    is OnlineLyricsResult.Found -> {
                        _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.LOADED)
                        _lyricsSourceLabels.value = _lyricsSourceLabels.value + (track.uriString to result.sourceLabel)
                    }
                    OnlineLyricsResult.Offline -> {
                        attemptedOnlineUris.remove(track.uriString)
                        _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.OFFLINE_UNAVAILABLE)
                    }
                    OnlineLyricsResult.NotFound -> {
                        _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.NOT_FOUND)
                    }
                    is OnlineLyricsResult.Error -> {
                        attemptedOnlineUris.remove(track.uriString)
                        _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to LyricsLookupStatus.ERROR)
                    }
                }
            } catch (ce: CancellationException) {
                attemptedOnlineUris.remove(track.uriString)
                if (_lyricsLookupStates.value[track.uriString] == LyricsLookupStatus.FETCHING_ONLINE) {
                    val fallback = if (connectivity.isCurrentlyOnline()) {
                        LyricsLookupStatus.IDLE
                    } else {
                        LyricsLookupStatus.OFFLINE_UNAVAILABLE
                    }
                    _lyricsLookupStates.value = _lyricsLookupStates.value + (track.uriString to fallback)
                }
                throw ce
            }
        }
    }

    fun saveLyrics(trackUri: String, rawText: String) {
        viewModelScope.launch {
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) {
                repository.deleteTrackLyrics(trackUri)
                _lyricsLookupStates.value = _lyricsLookupStates.value + (trackUri to LyricsLookupStatus.IDLE)
                _lyricsSourceLabels.value = _lyricsSourceLabels.value - trackUri
            } else {
                val existingOffset = currentLyrics.value?.offsetMs ?: _userSettings.value.defaultLyricsOffsetMs
                repository.saveTrackLyrics(trackUri, trimmed, existingOffset)
                _lyricsLookupStates.value = _lyricsLookupStates.value + (trackUri to LyricsLookupStatus.LOADED)
                _lyricsSourceLabels.value = _lyricsSourceLabels.value + (trackUri to "Saved")
            }
        }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        val current = currentLyrics.value ?: return
        val nextOffset = (current.offsetMs + deltaMs).coerceIn(-5000L, 5000L)
        setLyricsOffset(nextOffset)
    }

    fun setLyricsOffset(offsetMs: Long) {
        val current = currentLyrics.value ?: return
        val clamped = offsetMs.coerceIn(-5000L, 5000L)
        viewModelScope.launch {
            val saved = repository.getTrackLyrics(current.trackUri)
            if (saved != null) {
                repository.updateLyricsOffset(current.trackUri, clamped)
            } else if (current.rawText.isNotBlank()) {
                repository.saveTrackLyrics(current.trackUri, current.rawText, clamped)
            } else {
                updateSettings { it.copy(defaultLyricsOffsetMs = clamped) }
            }
        }
    }

    // Playlists
    fun createPlaylist(name: String) {
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { repository.renamePlaylist(playlistId, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addTrackToPlaylist(playlistId: Long, track: AudioTrack) {
        viewModelScope.launch { repository.addTrackToPlaylist(playlistId, track) }
    }

    fun removeTrackFromPlaylist(playlistId: Long, index: Int) {
        viewModelScope.launch { repository.removeTrackFromPlaylist(playlistId, index) }
    }

    fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { repository.moveTrackInPlaylist(playlistId, fromIndex, toIndex) }
    }

    // Real-Time DSP Effects Controls (live-updating without interrupting playback)
    private fun applyAndSaveEffects(transform: (AudioEffectsState) -> AudioEffectsState) {
        val next = transform(_effectsState.value)
        _effectsState.value = next
        app.currentEffectsState.value = next
        playback.applyEffects(next)
        viewModelScope.launch { prefs.saveEffectsState(next) }
    }

    fun toggleMasterEffects(enabled: Boolean) = applyAndSaveEffects {
        it.copy(masterEnabled = enabled)
    }

    fun applyEffectPreset(preset: AudioEffectPreset) = applyAndSaveEffects { cur ->
        when (preset) {
            AudioEffectPreset.NORMAL -> AudioEffectsState(
                masterEnabled = true,
                limiterEnabled = cur.limiterEnabled,
                activePreset = AudioEffectPreset.NORMAL
            )
            AudioEffectPreset.NIGHTCORE -> cur.copy(
                masterEnabled = true,
                speed = 1.22f,
                pitch = 1.22f,
                pitchLinkedToSpeed = true,
                eqEnabled = false,
                eqPreset = EqPreset.FLAT,
                eqBandsDb = EqPreset.FLAT.bandsDb,
                eqPreampDb = 0f,
                reverbEnabled = false,
                bassBoostEnabled = false,
                activePreset = AudioEffectPreset.NIGHTCORE
            )
            AudioEffectPreset.SLOW -> cur.copy(
                masterEnabled = true,
                speed = _userSettings.value.defaultSlowedSpeed.coerceIn(0.75f, 0.92f),
                pitch = _userSettings.value.defaultSlowedSpeed.coerceIn(0.75f, 0.92f),
                pitchLinkedToSpeed = true,
                reverbEnabled = true,
                reverbMode = ReverbMode.STUDIO,
                reverbIntensity = 0.48f,
                activePreset = AudioEffectPreset.SLOW
            )
            AudioEffectPreset.SUPER_SLOW -> cur.copy(
                masterEnabled = true,
                speed = 0.70f,
                pitch = 0.70f,
                pitchLinkedToSpeed = true,
                reverbEnabled = true,
                reverbMode = ReverbMode.AMBIENT,
                reverbIntensity = 0.68f,
                activePreset = AudioEffectPreset.SUPER_SLOW
            )
            AudioEffectPreset.BASS -> cur.copy(
                masterEnabled = true,
                speed = 1.00f,
                pitch = 1.00f,
                eqEnabled = true,
                eqPreset = EqPreset.BASS,
                eqBandsDb = EqPreset.BASS.bandsDb,
                eqPreampDb = EqPreset.BASS.preampDb,
                bassBoostEnabled = true,
                bassIntensity = 0.72f,
                activePreset = AudioEffectPreset.BASS
            )
            AudioEffectPreset.VOCAL -> cur.copy(
                masterEnabled = true,
                speed = 1.00f,
                pitch = 1.00f,
                eqEnabled = true,
                eqPreset = EqPreset.VOCAL,
                eqBandsDb = EqPreset.VOCAL.bandsDb,
                eqPreampDb = EqPreset.VOCAL.preampDb,
                bassBoostEnabled = false,
                activePreset = AudioEffectPreset.VOCAL
            )
        }
    }

    fun setSpeed(speed: Float) = applyAndSaveEffects { cur ->
        val clamped = speed.coerceIn(0.50f, 1.50f)
        val clean = if (abs(clamped - 1.00f) < 0.015f) 1.00f else clamped
        cur.copy(
            masterEnabled = true,
            speed = clean,
            pitch = if (cur.pitchLinkedToSpeed) clean else cur.pitch
        )
    }

    fun setPitch(pitch: Float) = applyAndSaveEffects { cur ->
        val clamped = pitch.coerceIn(0.50f, 1.50f)
        val clean = if (abs(clamped - 1.00f) < 0.015f) 1.00f else clamped
        cur.copy(
            masterEnabled = true,
            pitch = clean,
            pitchLinkedToSpeed = false
        )
    }

    fun togglePitchLinked(linked: Boolean) = applyAndSaveEffects { cur ->
        cur.copy(
            pitchLinkedToSpeed = linked,
            pitch = if (linked) cur.speed else cur.pitch
        )
    }

    fun resetSpeedAndPitch() = applyAndSaveEffects {
        it.copy(speed = 1.00f, pitch = 1.00f)
    }

    fun toggleEq(enabled: Boolean) = applyAndSaveEffects {
        it.copy(masterEnabled = true, eqEnabled = enabled)
    }

    fun setEqBand(index: Int, gainDb: Float) = applyAndSaveEffects { cur ->
        if (index !in 0..4) return@applyAndSaveEffects cur
        val updated = cur.eqBandsDb.toMutableList()
        while (updated.size < 5) updated.add(0f)
        updated[index] = gainDb.coerceIn(-12f, 12f)
        cur.copy(
            masterEnabled = true,
            eqEnabled = true,
            eqPreset = EqPreset.CUSTOM,
            eqBandsDb = updated
        )
    }

    fun setEqPreamp(preampDb: Float) = applyAndSaveEffects { cur ->
        cur.copy(
            masterEnabled = true,
            eqEnabled = true,
            eqPreampDb = preampDb.coerceIn(-6f, 6f)
        )
    }

    fun applyEqPreset(preset: EqPreset) = applyAndSaveEffects { cur ->
        if (preset == EqPreset.CUSTOM) {
            cur.copy(masterEnabled = true, eqEnabled = true, eqPreset = EqPreset.CUSTOM)
        } else {
            cur.copy(
                masterEnabled = true,
                eqEnabled = preset != EqPreset.FLAT,
                eqPreset = preset,
                eqBandsDb = preset.bandsDb,
                eqPreampDb = preset.preampDb
            )
        }
    }

    fun toggleReverb() = applyAndSaveEffects {
        it.copy(masterEnabled = true, reverbEnabled = !it.reverbEnabled)
    }

    fun setReverbMode(mode: ReverbMode) = applyAndSaveEffects {
        it.copy(masterEnabled = true, reverbEnabled = true, reverbMode = mode)
    }

    fun setReverbIntensity(intensity: Float) = applyAndSaveEffects {
        it.copy(
            masterEnabled = true,
            reverbEnabled = true,
            reverbIntensity = intensity.coerceIn(0f, 1f)
        )
    }

    fun toggleBassBoost() = applyAndSaveEffects {
        it.copy(masterEnabled = true, bassBoostEnabled = !it.bassBoostEnabled)
    }

    fun setBassIntensity(intensity: Float) = applyAndSaveEffects {
        it.copy(
            masterEnabled = true,
            bassBoostEnabled = true,
            bassIntensity = intensity.coerceIn(0f, 1f)
        )
    }

    fun toggleHardcore() = applyAndSaveEffects {
        it.copy(masterEnabled = true, hardcoreEnabled = !it.hardcoreEnabled)
    }

    fun setHardcoreIntensity(intensity: Float) = applyAndSaveEffects {
        it.copy(
            masterEnabled = true,
            hardcoreEnabled = true,
            hardcoreIntensity = intensity.coerceIn(0f, 1f)
        )
    }

    fun setHardcoreDrive(drive: Float) = applyAndSaveEffects {
        it.copy(
            masterEnabled = true,
            hardcoreEnabled = true,
            hardcoreDrive = drive.coerceIn(0f, 1f)
        )
    }

    fun toggleLofi() = applyAndSaveEffects {
        it.copy(masterEnabled = true, lofiEnabled = !it.lofiEnabled)
    }

    fun setLofiIntensity(intensity: Float) = applyAndSaveEffects {
        it.copy(
            masterEnabled = true,
            lofiEnabled = true,
            lofiIntensity = intensity.coerceIn(0f, 1f)
        )
    }

    fun toggleLimiter(enabled: Boolean) = applyAndSaveEffects {
        it.copy(limiterEnabled = enabled)
    }

    fun resetAllEffects() = applyAndSaveEffects {
        AudioEffectsState(masterEnabled = true)
    }

    // Settings
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(_userSettings.value)
        _userSettings.value = next
        viewModelScope.launch { prefs.saveUserSettings(next) }
    }

    fun setAccentTheme(theme: AppAccentTheme) = updateSettings { it.copy(accentTheme = theme) }
    fun setVisualizerStyle(style: VisualizerStyle) = updateSettings { it.copy(visualizerStyle = style) }
    fun setVisualizerBackground(bg: VisualizerBackground) = updateSettings { it.copy(visualizerBackground = bg) }

    // Visualizer lifecycle management (zero CPU when hidden)
    fun registerVisualizerObserver() {
        activeVisualizerCount++
        dsp.visualizerSubscribers.incrementAndGet()
        if (visualizerJob?.isActive != true) {
            startVisualizerLoop()
        }
    }

    fun unregisterVisualizerObserver() {
        activeVisualizerCount = (activeVisualizerCount - 1).coerceAtLeast(0)
        val remaining = dsp.visualizerSubscribers.decrementAndGet()
        if (remaining <= 0) {
            dsp.visualizerSubscribers.set(0)
            visualizerJob?.cancel()
            visualizerJob = null
            _visualizerFrame.value = VisualizerFrame.EMPTY
        }
    }

    private fun startVisualizerLoop() {
        visualizerJob?.cancel()
        visualizerJob = viewModelScope.launch {
            while (isActive && activeVisualizerCount > 0) {
                val playing = playbackState.value.isPlaying
                val sens = _userSettings.value.visualizerSensitivity
                val frame = analyzer.sampleFrame(playing, sens)
                _visualizerFrame.value = frame
                delay(if (playing) 22L else 75L)
            }
        }
    }

    // LIVE AUDIO FX: Offline Diatonic Vocal Harmony & Automatic Musical Key Detection
    private fun applyAndSaveLiveFx(transform: (LiveAudioFxState) -> LiveAudioFxState) {
        val next = transform(_liveFxState.value)
        _liveFxState.value = next
        app.currentLiveFxState.value = next
        liveFx.updateState(next)
        viewModelScope.launch { prefs.saveLiveFxState(next) }
    }

    fun setHarmonyEnabled(enabled: Boolean) = applyAndSaveLiveFx { it.copy(harmonyEnabled = enabled) }
    fun setHarmonyMode(mode: HarmonyMode) = applyAndSaveLiveFx { it.copy(harmonyMode = mode) }
    fun applyHarmonyVoicingPreset(preset: HarmonyVoicingPreset) = applyAndSaveLiveFx { cur ->
        cur.copy(harmonyEnabled = true, selectedIntervals = preset.intervals)
    }
    fun setHarmonyIntensity(value: Float) = applyAndSaveLiveFx {
        it.copy(harmonyIntensity = value.coerceIn(0f, 1f))
    }
    fun setHarmonyVolume(value: Float) = applyAndSaveLiveFx {
        it.copy(harmonyVolume = value.coerceIn(0f, 1.3f))
    }
    fun setInstrumentalHarmonyIntensity(value: Float) = applyAndSaveLiveFx {
        it.copy(instrumentalHarmonyIntensity = value.coerceIn(0f, 1f))
    }
    fun setInstrumentalHarmonyVolume(value: Float) = applyAndSaveLiveFx {
        it.copy(instrumentalHarmonyVolume = value.coerceIn(0f, 1.3f))
    }

    fun setVocalSeparationQuality(quality: VocalSeparationQuality) = applyAndSaveLiveFx {
        it.copy(vocalSeparationQuality = quality)
    }
    fun setProcessingQuality(quality: ProcessingQuality) = applyAndSaveLiveFx {
        it.copy(processingQuality = quality)
    }
    fun setAudioLatencyMode(mode: AudioLatencyMode) = applyAndSaveLiveFx {
        it.copy(latencyMode = mode)
    }
    fun setLiveFxOutputVolume(volume: Float) = applyAndSaveLiveFx {
        it.copy(outputVolume = volume.coerceIn(0.2f, 1.5f))
    }
    fun resetLiveFx() = applyAndSaveLiveFx { cur ->
        LiveAudioFxState(
            detectedKey = cur.detectedKey,
            detectedScale = cur.detectedScale
        )
    }

    private fun startKeyDetectionLoop() {
        if (keyDetectionJob?.isActive == true) return
        liveFx.keyDetectorSubscribers.incrementAndGet()
        keyDetectionJob = viewModelScope.launch {
            try {
                while (isActive) {
                    delay(420L)
                    if (!playbackState.value.isPlaying) continue
                    val info = withContext(Dispatchers.Default) {
                        keyDetector.analyzeFromLiveTap()
                    }
                    _detectedKeyInfo.value = info
                    if (info.isDetected) {
                        val cur = _liveFxState.value
                        if (cur.detectedKey != info.key || cur.detectedScale != info.scale) {
                            val updated = cur.copy(
                                detectedKey = info.key,
                                detectedScale = info.scale
                            )
                            _liveFxState.value = updated
                            app.currentLiveFxState.value = updated
                            liveFx.updateState(updated)
                        }
                    }
                }
            } finally {
                val rem = liveFx.keyDetectorSubscribers.decrementAndGet()
                if (rem < 0) liveFx.keyDetectorSubscribers.set(0)
            }
        }
    }

    private fun stopKeyDetectionLoop() {
        keyDetectionJob?.cancel()
        keyDetectionJob = null
    }

    fun registerLiveFxUiObserver() {
        activeLiveFxUiCount++
        if (liveFxTelemetryJob?.isActive != true) {
            liveFxTelemetryJob = viewModelScope.launch {
                while (isActive && activeLiveFxUiCount > 0) {
                    _liveFxTelemetry.value = liveFx.getTelemetry()
                    delay(if (playbackState.value.isPlaying) 55L else 140L)
                }
            }
        }
    }

    fun unregisterLiveFxUiObserver() {
        activeLiveFxUiCount = (activeLiveFxUiCount - 1).coerceAtLeast(0)
        if (activeLiveFxUiCount == 0) {
            liveFxTelemetryJob?.cancel()
            liveFxTelemetryJob = null
            _liveFxTelemetry.value = LiveFxTelemetry.EMPTY
        }
    }
}
