package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MusicRepository
import com.example.data.local.RecentlyPlayedEntity
import com.example.model.AppThemeMode
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.EQ_BAND_COUNT
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: MusicRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MusicRepository(database.musicDao())
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun defaultUserSettingsUseDarkThemeAndPlaybackNotifications() {
        val defaults = UserSettings()
        assertEquals(AppThemeMode.DARK, defaults.themeMode)
        assertTrue(defaults.notificationOverlayEnabled)
    }

    @Test
    fun eqPresetsAndReverbModesMatchSpecification() {
        assertEquals(8, EqPreset.entries.size)
        EqPreset.entries.forEach { preset ->
            assertEquals("${preset.label} must have 10 EQ bands", EQ_BAND_COUNT, preset.bandsDb.size)
        }
        assertEquals(
            listOf("Room", "Hall", "Ambient", "Deep Space"),
            ReverbMode.entries.map { it.label }
        )
    }

    @Test
    fun speedRangeAllowsPointTwoToTwoPointZeroWithLinkedPitch() {
        val slowFx = AudioEffectsState(masterEnabled = true, slowedEnabled = true, speed = 0.20f)
        assertEquals(0.20f, slowFx.effectiveSpeed, 0.0001f)
        assertEquals(0.20f, slowFx.effectivePitch, 0.0001f)

        val fastFx = AudioEffectsState(masterEnabled = true, slowedEnabled = true, speed = 2.00f)
        assertEquals(2.00f, fastFx.effectiveSpeed, 0.0001f)
        assertEquals(2.00f, fastFx.effectivePitch, 0.0001f)
    }

    @Test
    fun roomTracksRecentlyPlayedAndMostPlayedCounts() = runBlocking {
        val trackA = AudioTrack(
            id = 101L,
            title = "Midnight Drift",
            artist = "Nexora Artist",
            album = "Night Drive",
            albumId = 10L,
            durationMs = 195_000L,
            uriString = "content://media/external/audio/media/101",
            artworkUriString = null
        )
        val trackB = AudioTrack(
            id = 102L,
            title = "Obsidian Pulse",
            artist = "Studio Synth",
            album = "Deep Session",
            albumId = 11L,
            durationMs = 210_000L,
            uriString = "content://media/external/audio/media/102",
            artworkUriString = null
        )

        repository.recordTrackPlayed(trackA)
        repository.recordTrackPlayed(trackB)
        repository.recordTrackPlayed(trackA)

        val recent = repository.recentlyPlayed.first()
        assertEquals(2, recent.size)
        assertEquals("Midnight Drift", recent.first().title)

        val most = repository.mostPlayed.first()
        assertEquals(2, most.size)
        assertEquals("Midnight Drift", most.first().track.title)
        assertEquals(2, most.first().playCount)
        assertEquals(1, most[1].playCount)

        database.musicDao().upsertRecentlyPlayed(
            RecentlyPlayedEntity(
                trackUri = "content://media/external/audio/media/103",
                trackId = 103L,
                title = "Echo Hall",
                artist = "Spatial",
                album = "Live",
                albumId = 12L,
                durationMs = 120_000L,
                artworkUri = null,
                playedAt = 9_999_999_999_999L
            )
        )
        assertEquals("Echo Hall", repository.recentlyPlayed.first().first().title)
    }
}
