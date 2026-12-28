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
import com.example.data.scanner.LocalMusicScanner
import com.example.model.AudioEffectsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VelvetWaveApplication : Application(), ImageLoaderFactory {

    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    val dspProcessor: VelvetDspAudioProcessor by lazy { VelvetDspAudioProcessor() }
    val visualizerAnalyzer: AudioVisualizerAnalyzer by lazy { AudioVisualizerAnalyzer(dspProcessor) }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val musicRepository: MusicRepository by lazy { MusicRepository(database.musicDao()) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val localMusicScanner: LocalMusicScanner by lazy { LocalMusicScanner(this) }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = this,
            dspProcessor = dspProcessor,
            musicRepository = musicRepository,
            preferencesRepository = preferencesRepository
        )
    }

    val currentEffectsState = MutableStateFlow(AudioEffectsState())

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.18)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("artwork_cache"))
                    .maxSizeBytes(48L * 1024L * 1024L)
                    .build()
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            try {
                val savedEffects = preferencesRepository.effectsState.first()
                currentEffectsState.value = savedEffects
                dspProcessor.updateEffectsState(savedEffects)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }
}
