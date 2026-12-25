package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response as OkHttpResponse
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.CopyOnWriteArrayList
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
        private const val USER_AGENT = "SonicFlow/2.0 (https://lrclib.net)"
        private const val CACHE_DIR_NAME = "lrclib_http_cache"
        private const val CACHE_SIZE_BYTES = 15L * 1024L * 1024L
        private const val MAX_AGE_SECONDS = 604_800 // 7 days
        private const val MAX_STALE_OFFLINE_SECONDS = 2_592_000 // 30 days
        private val RETRY_BACKOFF_MS = longArrayOf(400L, 1000L)
        private val RETRYABLE_HTTP_CODES = setOf(429, 502, 503, 504)

        private val retryListeners = CopyOnWriteArrayList<() -> Unit>()

        internal fun addRetryListener(listener: () -> Unit) {
            retryListeners.add(listener)
        }

        internal fun removeRetryListener(listener: () -> Unit) {
            retryListeners.remove(listener)
        }

        fun create(
            cacheDir: File? = null,
            connectivity: ConnectivityChecker? = null
        ): LrclibApi {
            val clientBuilder = OkHttpClient.Builder()
                .connectionPool(ConnectionPool(5, 2, TimeUnit.MINUTES))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(Interceptor { chain ->
                    val original = chain.request()
                    val builder = original.newBuilder()
                        // Do not set Accept-Encoding manually so OkHttp handles transparent gzip/deflate
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")

                    if (connectivity != null) {
                        when {
                            !connectivity.isCurrentlyOnline() -> {
                                builder.cacheControl(
                                    CacheControl.Builder()
                                        .onlyIfCached()
                                        .maxStale(MAX_STALE_OFFLINE_SECONDS, TimeUnit.SECONDS)
                                        .build()
                                )
                            }
                            connectivity.isLowBandwidth() && !original.cacheControl.noCache && !original.cacheControl.noStore -> {
                                builder.cacheControl(
                                    CacheControl.Builder()
                                        .maxStale(MAX_AGE_SECONDS, TimeUnit.SECONDS)
                                        .build()
                                )
                            }
                        }
                    }

                    chain.proceed(builder.build())
                })
                .addInterceptor(createRetryInterceptor(connectivity))
                .addNetworkInterceptor(Interceptor { chain ->
                    val response = chain.proceed(chain.request())
                    if (response.isSuccessful) {
                        response.newBuilder()
                            .removeHeader("Pragma")
                            .header("Cache-Control", "public, max-age=$MAX_AGE_SECONDS")
                            .build()
                    } else {
                        response
                    }
                })

            if (cacheDir != null) {
                runCatching {
                    val dir = File(cacheDir, CACHE_DIR_NAME)
                    if (!dir.exists()) dir.mkdirs()
                    clientBuilder.cache(Cache(dir, CACHE_SIZE_BYTES))
                }
            }

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(clientBuilder.build())
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(LrclibApi::class.java)
        }

        private fun createRetryInterceptor(connectivity: ConnectivityChecker?): Interceptor {
            return Interceptor { chain ->
                val request = chain.request()
                var lastException: IOException? = null

                for (attempt in 0..RETRY_BACKOFF_MS.size) {
                    if (chain.call().isCanceled()) {
                        throw IOException("Canceled")
                    }

                    val response: OkHttpResponse? = try {
                        chain.proceed(request)
                    } catch (e: IOException) {
                        if (chain.call().isCanceled() || !isRetryableException(e)) {
                            throw e
                        }
                        lastException = e
                        null
                    }

                    if (response != null) {
                        val isOfflineCacheMiss = request.cacheControl.onlyIfCached ||
                            (connectivity != null && !connectivity.isCurrentlyOnline())
                        if (response.code !in RETRYABLE_HTTP_CODES || isOfflineCacheMiss || attempt == RETRY_BACKOFF_MS.size) {
                            return@Interceptor response
                        }
                        response.close()
                    }

                    if (attempt == RETRY_BACKOFF_MS.size) {
                        throw lastException ?: IOException("Request failed after retries")
                    }

                    if (chain.call().isCanceled() || (connectivity != null && !connectivity.isCurrentlyOnline())) {
                        throw lastException ?: IOException("Request aborted while offline or canceled")
                    }

                    retryListeners.forEach { listener -> runCatching { listener() } }
                    try {
                        Thread.sleep(RETRY_BACKOFF_MS[attempt])
                    } catch (ie: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw IOException("Request interrupted during retry backoff", ie)
                    }
                }

                throw lastException ?: IOException("Request failed after retries")
            }
        }

        private fun isRetryableException(e: IOException): Boolean =
            e is SocketTimeoutException || e is EOFException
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
        """\s*[\[(](official\s*(hd|hq|4k)?\s*(video|audio|music\s*video|lyric\s*video|visualizer)|lyrics?|hd|hq|4k|mp3|flac|slowed\s*\+?\s*reverb|nightcore|sped\s*up|remaster(?:ed)?(?:\s+\d{4})?|explicit|clean|bonus\s*track|deluxe\s*edition|radio\s*edit|visualizer|audio|video)[^)\]]*[\])]""",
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
