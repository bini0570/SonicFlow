package com.example

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.audio.AudioVisualizerAnalyzer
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VelvetWaveApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val dspProcessor: VelvetDspAudioProcessor by lazy { VelvetDspAudioProcessor() }
    val visualizerAnalyzer: AudioVisualizerAnalyzer by lazy { AudioVisualizerAnalyzer(dspProcessor) }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val musicRepository: MusicRepository by lazy { MusicRepository(database.musicDao()) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val localMusicScanner: LocalMusicScanner by lazy { LocalMusicScanner(this) }
    val networkConnectivityMonitor: NetworkConnectivityMonitor by lazy { NetworkConnectivityMonitor(this) }
    val lrclibApi: LrclibApi by lazy { LrclibApi.create(cacheDir = cacheDir, connectivity = networkConnectivityMonitor) }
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

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("artwork_cache"))
                    .maxSizeBytes(40L * 1024L * 1024L)
                    .build()
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowHardware(true)
            .crossfade(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                val savedEffects = preferencesRepository.effectsState.first()
                currentEffectsState.value = savedEffects
                dspProcessor.updateEffectsState(savedEffects)
            }
        }
    }
}
