package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class LrclibTrackDto(
    val id: Long = 0L,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

interface LrclibApi {
    @GET("api/get")
    suspend fun getTrack(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") duration: Int? = null
    ): Response<LrclibTrackDto>

    @GET("api/search")
    suspend fun searchTracks(
        @Query("q") query: String? = null,
        @Query("track_name") trackName: String? = null,
        @Query("artist_name") artistName: String? = null,
        @Query("album_name") albumName: String? = null
    ): Response<List<LrclibTrackDto>>

    companion object {
        private const val BASE_URL = "https://lrclib.net/"
        private const val USER_AGENT = "SonicFlow/1.0 (https://lrclib.net)"

        fun create(): LrclibApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .addInterceptor(Interceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                })
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(LrclibApi::class.java)
        }
    }
}

data class NormalizedLyricsQuery(
    val title: String,
    val artist: String,
    val album: String?,
    val durationSec: Int?
)

object LyricsQueryNormalizer {

    private val audioExtRegex = Regex("""\.(mp3|flac|wav|m4a|ogg|aac|opus|wma)$""", RegexOption.IGNORE_CASE)
    private val leadingTrackNumRegex = Regex("""^\d{1,3}\s*[-._)]\s*""")
    private val noisyTagRegex = Regex(
        """\s*[\[(](official\s*(video|audio|music\s*video|lyric\s*video)|lyrics?|hd|hq|4k|mp3|flac|slowed\s*\+?\s*reverb|nightcore|sped\s*up)[^)\]]*[\])]""",
        RegexOption.IGNORE_CASE
    )
    private val featuringRegex = Regex("""\s*[\[(]?(feat\.?|ft\.?)\s+[^)\]]+[\])]?""", RegexOption.IGNORE_CASE)
    private val multiSpaceRegex = Regex("""\s{2,}""")

    fun normalize(
        rawTitle: String,
        rawArtist: String,
        rawAlbum: String,
        durationMs: Long
    ): NormalizedLyricsQuery {
        var title = cleanText(rawTitle)
        var artist = cleanArtist(rawArtist)

        // Many local files put "Artist - Song Title" into the title tag when artist is unknown
        if (artist.isBlank() && title.contains(" - ")) {
            val parts = title.split(" - ", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                artist = parts[0].trim()
                title = parts[1].trim()
            }
        }

        val album = cleanAlbum(rawAlbum)
        val durationSec = (durationMs / 1000L).toInt().takeIf { it in 10..3600 }
        return NormalizedLyricsQuery(
            title = title.ifBlank { rawTitle.trim() },
            artist = artist,
            album = album,
            durationSec = durationSec
        )
    }

    fun stripFeaturing(text: String): String =
        text.replace(featuringRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()

    private fun cleanText(input: String): String {
        return input
            .trim()
            .replace(audioExtRegex, "")
            .replace(leadingTrackNumRegex, "")
            .replace(noisyTagRegex, "")
            .replace("_", " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun cleanArtist(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("Unknown Artist", ignoreCase = true) ||
            trimmed.equals("Unknown", ignoreCase = true)
        ) {
            return ""
        }
        return trimmed.replace(multiSpaceRegex, " ").trim()
    }

    private fun cleanAlbum(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isBlank() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("Unknown Album", ignoreCase = true) ||
            trimmed.equals("Unknown", ignoreCase = true)
        ) {
            return null
        }
        return trimmed
    }
}
