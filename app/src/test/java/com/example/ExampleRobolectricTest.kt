package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MusicRepository
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.EqPreset
import com.example.model.LrcParser
import com.example.model.ReverbMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: MusicRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SonicFlow", context.getString(R.string.app_name))
    }

    @Test
    fun `playlist create add reorder remove and rename persist in Room`() = runTest {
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

        repository.moveTrackInPlaylist(pid, 0, 1)
        playlists = repository.playlists.first()
        assertEquals(listOf("Neon Echoes", "Midnight Drive"), playlists[0].tracks.map { it.title })

        repository.renamePlaylist(pid, "Bass & Reverb")
        repository.removeTrackFromPlaylist(pid, 0)
        playlists = repository.playlists.first()
        assertEquals("Bass & Reverb", playlists[0].name)
        assertEquals(listOf("Midnight Drive"), playlists[0].tracks.map { it.title })
    }

    @Test
    fun `recently played persists tracks`() = runTest {
        val t1 = AudioTrack(1L, "Track One", "Artist A", "Album 1", 10L, 120_000L, "content://audio/1", null)
        repository.recordRecentlyPlayed(t1)
        val recent = repository.recentlyPlayed.first()
        assertEquals(1, recent.size)
        assertEquals("Track One", recent[0].title)
    }

    @Test
    fun `track lyrics save observe offset update and delete persist in Room`() = runTest {
        val uri = "content://audio/42"
        val lrc = "[00:05.00]First line\n[00:12.50]Second line"
        repository.saveTrackLyrics(uri, lrc, offsetMs = 250L)

        val saved = repository.observeTrackLyrics(uri).first()
        assertEquals(lrc, saved?.rawLyrics)
        assertEquals(250L, saved?.offsetMs)

        repository.updateLyricsOffset(uri, -400L)
        val updated = repository.getTrackLyrics(uri)
        assertEquals(-400L, updated?.offsetMs)

        repository.deleteTrackLyrics(uri)
        assertNull(repository.getTrackLyrics(uri))
    }

    @Test
    fun `lrc parser parses timestamps sorts lines and computes active line with offset`() {
        val raw = """
            [ar:Luna Echo]
            [offset:500]
            [00:15.00]Third line
            [00:02.00][00:08.50]Chorus line
        """.trimIndent()

        val parsed = LrcParser.parse("content://audio/99", raw)
        assertTrue(parsed.isSynced)
        assertEquals(500L, parsed.offsetMs)
        assertEquals(3, parsed.lines.size)
        assertEquals(2000L, parsed.lines[0].timestampMs)
        assertEquals(8500L, parsed.lines[1].timestampMs)
        assertEquals(15000L, parsed.lines[2].timestampMs)

        // At 1600ms + 500ms offset = 2100ms -> line 0 is active
        assertEquals(0, LrcParser.activeLineIndex(parsed, 1600L))
        // At 8100ms + 500ms = 8600ms -> line 1 is active
        assertEquals(1, LrcParser.activeLineIndex(parsed, 8100L))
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
