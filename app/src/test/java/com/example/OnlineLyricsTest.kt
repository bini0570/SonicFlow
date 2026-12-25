package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MusicRepository
import com.example.data.remote.ConnectivityChecker
import com.example.data.remote.LrclibApi
import com.example.data.remote.LrclibTrackDto
import com.example.data.remote.LyricsQueryNormalizer
import com.example.data.remote.OnlineLyricsRepository
import com.example.data.remote.OnlineLyricsResult
import com.example.model.AudioTrack
import com.example.model.LyricLine
import com.example.model.LyricsLookupStatus
import com.example.model.LyricsUiState
import com.example.model.TrackLyrics
import com.example.ui.player.LyricsView
import com.example.ui.theme.VelvetWaveTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineLyricsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var musicRepository: MusicRepository

    private val sampleTrack = AudioTrack(
        id = 1L,
        title = "01 - Midnight City (Official Audio).mp3",
        artist = "<unknown>",
        album = "<unknown>",
        albumId = 2L,
        durationMs = 243_000L,
        uriString = "content://media/external/audio/media/999",
        artworkUriString = null
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        musicRepository = MusicRepository(db.musicDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `query normalizer cleans filename tags and splits artist from title`() {
        val query = LyricsQueryNormalizer.normalize(
            rawTitle = "02. Knife Party - Power Glove [Official Audio].mp3",
            rawArtist = "<unknown>",
            rawAlbum = "Unknown Album",
            durationMs = 261_000L
        )
        assertEquals("Power Glove", query.title)
        assertEquals("Knife Party", query.artist)
        assertEquals(null, query.album)
        assertEquals(261, query.durationSec)
    }

    @Test
    fun `online lyrics repository returns offline when disconnected`() = runTest {
        val fakeApi = FakeLrclibApi()
        val connectivity = FakeConnectivityChecker(online = false)
        val repo = OnlineLyricsRepository(fakeApi, musicRepository, connectivity)

        val result = repo.fetchAndCacheLyrics(sampleTrack)
        assertEquals(OnlineLyricsResult.Offline, result)
        assertEquals(0, fakeApi.getCallCount)
        assertEquals(0, fakeApi.searchCallCount)
    }

    @Test
    fun `online lyrics repository propagates CancellationException instead of returning Error`() = runTest {
        val cancellingApi = object : LrclibApi {
            override suspend fun getTrack(
                trackName: String,
                artistName: String,
                albumName: String?,
                duration: Int?
            ): Response<LrclibTrackDto> {
                throw CancellationException("Track switched")
            }

            override suspend fun searchTracks(
                query: String?,
                trackName: String?,
                artistName: String?,
                albumName: String?
            ): Response<List<LrclibTrackDto>> {
                throw CancellationException("Track switched")
            }
        }
        val repo = OnlineLyricsRepository(cancellingApi, musicRepository, FakeConnectivityChecker(online = true))

        var cancelled = false
        try {
            repo.fetchAndCacheLyrics(
                sampleTrack.copy(title = "Power Glove", artist = "Knife Party")
            )
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue("CancellationException should propagate out of fetchAndCacheLyrics", cancelled)
    }

    @Test
    fun `online lyrics repository falls back to search and caches synced lyrics into Room`() = runTest {
        val fakeApi = FakeLrclibApi(
            getResponse = Response.error(404, "Not Found".toResponseBody("text/plain".toMediaType())),
            searchResponses = listOf(
                Response.success(
                    listOf(
                        LrclibTrackDto(
                            id = 10L,
                            trackName = "Midnight City",
                            artistName = "M83",
                            duration = 244.0,
                            plainLyrics = "Waiting in a car",
                            syncedLyrics = "[00:12.00]Waiting in a car\n[00:16.50]Waiting for a ride in the dark"
                        )
                    )
                )
            )
        )
        val connectivity = FakeConnectivityChecker(online = true)
        val repo = OnlineLyricsRepository(fakeApi, musicRepository, connectivity)

        val result = repo.fetchAndCacheLyrics(sampleTrack)
        assertTrue(result is OnlineLyricsResult.Found)
        val found = result as OnlineLyricsResult.Found
        assertTrue(found.isSynced)
        assertEquals("LRCLIB • Synced", found.sourceLabel)

        val cached = musicRepository.getTrackLyrics(sampleTrack.uriString)
        assertNotNull(cached)
        assertTrue(cached!!.rawLyrics.contains("[00:12.00]Waiting in a car"))
    }

    @Test
    fun `lyrics view renders loading, offline retry, and live synced source states`() {
        var retryClicks = 0
        var showLoading by androidx.compose.runtime.mutableStateOf(true)
        var isOnlineState by androidx.compose.runtime.mutableStateOf(false)
        var loadedLyrics by androidx.compose.runtime.mutableStateOf<TrackLyrics?>(null)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                val loading = showLoading
                val online = isOnlineState
                val lyrics = loadedLyrics
                val uiState = LyricsUiState(
                    trackUri = sampleTrack.uriString,
                    trackTitle = "Power Glove",
                    trackArtist = "Knife Party",
                    lyrics = lyrics,
                    isLoading = loading,
                    isOnline = online,
                    status = when {
                        loading -> LyricsLookupStatus.FETCHING_ONLINE
                        lyrics != null -> LyricsLookupStatus.LOADED
                        !online -> LyricsLookupStatus.OFFLINE_UNAVAILABLE
                        else -> LyricsLookupStatus.IDLE
                    },
                    sourceLabel = if (lyrics != null) "LRCLIB • Synced" else null
                )
                LyricsView(
                    lyrics = lyrics,
                    positionMs = 13_000L,
                    showOfflineBadge = true,
                    accentColor = Color(0xFF141418),
                    onSeekTo = {},
                    onAdjustOffset = {},
                    onSaveLyrics = {},
                    lyricsUiState = uiState,
                    onRetryOnline = { retryClicks++ }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("lyrics_loading_state").assertIsDisplayed()

        // Transition to offline state
        showLoading = false
        isOnlineState = false
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("lyrics_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("lyrics_retry_button").performClick()
        assertEquals(1, retryClicks)

        // Transition to loaded Shazam-style synced lyrics
        loadedLyrics = TrackLyrics(
            trackUri = sampleTrack.uriString,
            rawText = "[00:12.00]First synced line\n[00:18.00]Second synced line",
            lines = listOf(
                LyricLine(12_000L, "First synced line"),
                LyricLine(18_000L, "Second synced line")
            ),
            isSynced = true,
            offsetMs = 0L,
            isSavedOffline = true
        )
        isOnlineState = true
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithTag("lyrics_source_pill").assertIsDisplayed()
        composeRule.onNodeWithText("LRCLIB • Synced").assertIsDisplayed()
        composeRule.onNodeWithTag("lyrics_offline_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("lyrics_refresh_button").performClick()
        assertEquals(2, retryClicks)
    }

    private class FakeConnectivityChecker(online: Boolean) : ConnectivityChecker {
        private val state = MutableStateFlow(online)
        override val isOnline: StateFlow<Boolean> = state
        override fun isCurrentlyOnline(): Boolean = state.value
    }

    private class FakeLrclibApi(
        private val getResponse: Response<LrclibTrackDto> = Response.error(
            404,
            "Not Found".toResponseBody("text/plain".toMediaType())
        ),
        private val searchResponses: List<Response<List<LrclibTrackDto>>> = listOf(Response.success(emptyList()))
    ) : LrclibApi {
        var getCallCount = 0
        var searchCallCount = 0

        override suspend fun getTrack(
            trackName: String,
            artistName: String,
            albumName: String?,
            duration: Int?
        ): Response<LrclibTrackDto> {
            getCallCount++
            return getResponse
        }

        override suspend fun searchTracks(
            query: String?,
            trackName: String?,
            artistName: String?,
            albumName: String?
        ): Response<List<LrclibTrackDto>> {
            val idx = searchCallCount.coerceAtMost(searchResponses.lastIndex)
            searchCallCount++
            return searchResponses[idx]
        }
    }
}
