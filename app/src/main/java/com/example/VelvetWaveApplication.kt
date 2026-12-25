package com.example

import android.app.Application
import com.example.audio.AudioVisualizerAnalyzer
import com.example.audio.LiveAudioFxProcessor
import com.example.audio.MusicalKeyDetector
import com.example.audio.PlaybackController
import com.example.audio.VelvetDspAudioProcessor
import com.example.data.local.AppDatabase
import com.example.data.local.MusicRepository
import com.example.data.local.PreferencesRepository
import com.example.data.remote.LrclibApi
import com.example.data.remote.NetworkConnectivityMonitor
import com.example.data.remote.OnlineLyricsRepository
import com.example.data.scanner.LocalMusicScanner
import com.example.model.AudioEffectsState
import com.example.model.LiveAudioFxState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VelvetWaveApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val dspProcessor: VelvetDspAudioProcessor by lazy { VelvetDspAudioProcessor() }
    val liveAudioFxProcessor: LiveAudioFxProcessor by lazy { LiveAudioFxProcessor() }
    val musicalKeyDetector: MusicalKeyDetector by lazy { MusicalKeyDetector(liveAudioFxProcessor) }
    val visualizerAnalyzer: AudioVisualizerAnalyzer by lazy { AudioVisualizerAnalyzer(dspProcessor) }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val musicRepository: MusicRepository by lazy { MusicRepository(database.musicDao()) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val localMusicScanner: LocalMusicScanner by lazy { LocalMusicScanner(this) }
    val networkConnectivityMonitor: NetworkConnectivityMonitor by lazy { NetworkConnectivityMonitor(this) }
    val lrclibApi: LrclibApi by lazy { LrclibApi.create() }
    val onlineLyricsRepository: OnlineLyricsRepository by lazy {
        OnlineLyricsRepository(
            api = lrclibApi,
            musicRepository = musicRepository,
            connectivity = networkConnectivityMonitor
        )
    }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = this,
            dspProcessor = dspProcessor,
            musicRepository = musicRepository
        )
    }

    val currentEffectsState = MutableStateFlow(AudioEffectsState())
    val currentLiveFxState = MutableStateFlow(LiveAudioFxState())

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                val savedEffects = preferencesRepository.effectsState.first()
                currentEffectsState.value = savedEffects
                dspProcessor.updateEffectsState(savedEffects)

                val savedLiveFx = preferencesRepository.liveFxState.first()
                currentLiveFxState.value = savedLiveFx
                liveAudioFxProcessor.updateState(savedLiveFx)
            }
        }
    }
}
