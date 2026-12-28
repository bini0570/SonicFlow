package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MusicRepository
import com.example.data.local.PreferencesRepository
import com.example.model.AppAccentTheme
import com.example.model.AppThemeMode
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.UserSettings
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: MusicRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MusicRepository(db.musicDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches SonicFlow`() {
        assertEquals("SonicFlow", context.getString(R.string.app_name))
    }

    @Test
    fun `playlist create add reorder remove rename and delete persist in Room`() = runTest {
        val pid = repository.createPlaylist("Late Night Slowed")
        assertTrue(pid > 0)

        val t1 = AudioTrack(1L, "Midnight Drive", "Artist A", "Album 1", 10L, 180_000L, "content://audio/1", null)
        val t2 = AudioTrack(2L, "Neon Echoes", "Artist B", "Album 2", 11L, 210_000L, "content://audio/2", null)
        repository.addTrackToPlaylist(pid, t1)
        repository.addTrackToPlaylist(pid, t2)

        var playlists = repository.playlists.first()
        assertEquals(1, playlists.size)
        assertEquals("Late Night Slowed", playlists[0].name)
        assertEquals(listOf("Midnight Drive", "Neon Echoes"), playlists[0].tracks.map { it.title })
        assertEquals(390_000L, playlists[0].totalDurationMs)

        repository.moveTrackInPlaylist(pid, 0, 1)
        playlists = repository.playlists.first()
        assertEquals(listOf("Neon Echoes", "Midnight Drive"), playlists[0].tracks.map { it.title })

        repository.renamePlaylist(pid, "Bass & Reverb")
        repository.removeTrackFromPlaylist(pid, 0)
        playlists = repository.playlists.first()
        assertEquals("Bass & Reverb", playlists[0].name)
        assertEquals(listOf("Midnight Drive"), playlists[0].tracks.map { it.title })

        repository.deletePlaylist(pid)
        assertTrue(repository.playlists.first().isEmpty())
    }

    @Test
    fun `recently played persists and clears cleanly`() = runTest {
        val t1 = AudioTrack(1L, "Track One", "Artist A", "Album 1", 10L, 120_000L, "content://audio/1", null)
        val t2 = AudioTrack(2L, "Track Two", "Artist B", "Album 1", 10L, 150_000L, "content://audio/2", null)
        repository.recordRecentlyPlayed(t1)
        repository.recordRecentlyPlayed(t2)

        val recent = repository.recentlyPlayed.first()
        assertEquals(2, recent.size)

        repository.clearRecentlyPlayed()
        assertTrue(repository.recentlyPlayed.first().isEmpty())
    }

    @Test
    fun `preferences persist theme mode crossfade and favorites`() = runTest {
        val prefs = PreferencesRepository(context)
        val defaults = prefs.userSettings.first()
        assertEquals(AppThemeMode.LIGHT, defaults.themeMode)
        assertEquals(AppAccentTheme.EMERALD_PULSE, defaults.accentTheme)

        prefs.saveUserSettings(
            UserSettings(
                themeMode = AppThemeMode.DARK,
                crossfadeDurationSec = 6,
                accentTheme = AppAccentTheme.MINT_TEAL
            )
        )
        val updated = prefs.userSettings.first()
        assertEquals(AppThemeMode.DARK, updated.themeMode)
        assertEquals(6, updated.crossfadeDurationSec)
        assertEquals(AppAccentTheme.MINT_TEAL, updated.accentTheme)

        prefs.toggleFavorite("content://audio/42")
        assertTrue("content://audio/42" in prefs.favoriteUris.first())
        prefs.toggleFavorite("content://audio/42")
        assertFalse("content://audio/42" in prefs.favoriteUris.first())
    }

    @Test
    fun `audio track quality badge and duration formatters behave accurately`() {
        val flac = AudioTrack(
            id = 1L,
            title = "Lossless Cut",
            artist = "Studio",
            album = "Master",
            albumId = 1L,
            durationMs = 245_000L,
            uriString = "content://audio/lossless.flac",
            artworkUriString = null,
            mimeType = "audio/flac"
        )
        assertEquals("FLAC", flac.qualityBadge)
        assertTrue(flac.isLossless)

        val mp3 = AudioTrack(
            id = 2L,
            title = "Radio Edit",
            artist = "Band",
            album = "Single",
            albumId = 2L,
            durationMs = 185_000L,
            uriString = "content://audio/track.mp3",
            artworkUriString = null,
            mimeType = "audio/mpeg",
            bitrateKbps = 320
        )
        assertEquals("MP3 • 320k", mp3.qualityBadge)
        assertFalse(mp3.isLossless)

        assertEquals("4:05", formatDuration(245_000L))
        assertEquals("1:01:05", formatDuration(3_665_000L))
        assertEquals("1 hr 5 min", formatTotalDuration(3_900_000L))
    }

    @Test
    fun `effects state reflects speed pitch eq reverb and master bypass`() {
        val custom = AudioEffectsState(
            masterEnabled = true,
            speed = 0.85f,
            pitch = 0.90f,
            eqEnabled = true,
            eqPreset = EqPreset.VOCAL,
            reverbEnabled = true,
            reverbMode = ReverbMode.AMBIENT,
            reverbIntensity = 0.70f
        )
        assertEquals(0.85f, custom.effectiveSpeed, 0.001f)
        assertEquals(0.90f, custom.effectivePitch, 0.001f)
        assertTrue(custom.hasAnyActiveEffect())
        assertTrue(custom.activeSummaryTags().any { it.contains("Ambient") })

        val bypassed = custom.copy(masterEnabled = false)
        assertEquals(1.00f, bypassed.effectiveSpeed, 0.001f)
        assertEquals(1.00f, bypassed.effectivePitch, 0.001f)
        assertEquals(listOf("Bypassed"), bypassed.activeSummaryTags())
    }
}
