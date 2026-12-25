package com.example.data.remote

import com.example.data.local.MusicRepository
import com.example.model.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

sealed interface OnlineLyricsResult {
    data class Found(
        val rawLyrics: String,
        val isSynced: Boolean,
        val sourceLabel: String
    ) : OnlineLyricsResult

    data object Offline : OnlineLyricsResult
    data object NotFound : OnlineLyricsResult
    data class Error(val message: String? = null) : OnlineLyricsResult
}

class OnlineLyricsRepository(
    private val api: LrclibApi,
    private val musicRepository: MusicRepository,
    private val connectivity: ConnectivityChecker
) {
    private class InFlightRequest(val deferred: Deferred<OnlineLyricsResult>) {
        val waiters = AtomicInteger(0)
    }

    private val requestScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightRequests = ConcurrentHashMap<String, InFlightRequest>()
    private val notFoundCache = ConcurrentHashMap<String, Long>()

    suspend fun fetchAndCacheLyrics(
        track: AudioTrack,
        defaultOffsetMs: Long = 0L,
        lowBandwidth: Boolean = connectivity.isLowBandwidth(),
        forceRefresh: Boolean = false,
        onRetrying: (() -> Unit)? = null
    ): OnlineLyricsResult = withContext(Dispatchers.IO) {
        if (!connectivity.isCurrentlyOnline()) {
            return@withContext OnlineLyricsResult.Offline
        }

        val key = track.uriString
        if (forceRefresh) {
            notFoundCache.remove(key)
        } else {
            val cachedNotFoundAt = notFoundCache[key]
            if (cachedNotFoundAt != null) {
                val ttlMs = if (lowBandwidth) NOT_FOUND_TTL_LOW_BW_MS else NOT_FOUND_TTL_FAST_MS
                if (System.currentTimeMillis() - cachedNotFoundAt < ttlMs) {
                    return@withContext OnlineLyricsResult.NotFound
                } else {
                    notFoundCache.remove(key, cachedNotFoundAt)
                }
            }
        }

        val entry = synchronized(inFlightRequests) {
            val existing = inFlightRequests[key]
            if (existing != null && existing.deferred.isActive) {
                existing.waiters.incrementAndGet()
                existing
            } else {
                val deferred = requestScope.async(start = CoroutineStart.LAZY) {
                    executeFetch(
                        track = track,
                        defaultOffsetMs = defaultOffsetMs,
                        lowBandwidth = lowBandwidth,
                        forceRefresh = forceRefresh
                    )
                }
                val created = InFlightRequest(deferred)
                created.waiters.incrementAndGet()
                inFlightRequests[key] = created
                deferred.invokeOnCompletion {
                    inFlightRequests.remove(key, created)
                }
                created
            }
        }

        val retryListener = onRetrying?.let { callback ->
            val listener: () -> Unit = { callback() }
            LrclibApi.addRetryListener(listener)
            listener
        }

        try {
            entry.deferred.start()
            entry.deferred.await()
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            if (retryListener != null) {
                LrclibApi.removeRetryListener(retryListener)
            }
            if (entry.waiters.decrementAndGet() <= 0) {
                inFlightRequests.remove(key, entry)
                if (entry.deferred.isActive) {
                    entry.deferred.cancel()
                }
            }
        }
    }

    private suspend fun executeFetch(
        track: AudioTrack,
        defaultOffsetMs: Long,
        lowBandwidth: Boolean,
        forceRefresh: Boolean
    ): OnlineLyricsResult {
        val query = LyricsQueryNormalizer.normalize(
            rawTitle = track.title,
            rawArtist = track.artist,
            rawAlbum = track.album,
            durationMs = track.durationMs
        )
        if (query.title.isBlank()) {
            notFoundCache[track.uriString] = System.currentTimeMillis()
            return OnlineLyricsResult.NotFound
        }

        return try {
            // 1. Always try exact /api/get first (smallest single payload)
            if (query.artist.isNotBlank()) {
                val exactResp = api.getTrack(
                    trackName = query.title,
                    artistName = query.artist,
                    albumName = query.album,
                    duration = query.durationSec
                )
                if (exactResp.isSuccessful) {
                    val body = exactResp.body()
                    val bestText = body?.syncedLyrics?.takeIf { it.isNotBlank() }
                        ?: body?.plainLyrics?.takeIf { it.isNotBlank() }
                    if (bestText != null) {
                        val isSynced = !body?.syncedLyrics.isNullOrBlank()
                        notFoundCache.remove(track.uriString)
                        musicRepository.saveTrackLyrics(track.uriString, bestText, defaultOffsetMs)
                        return OnlineLyricsResult.Found(
                            rawLyrics = bestText,
                            isSynced = isSynced,
                            sourceLabel = buildSourceLabel(isSynced = isSynced, lowBandwidth = lowBandwidth)
                        )
                    }
                }
            }

            // 2. Structured /api/search fallback only when /api/get returned empty or 404
            val cleanTitleNoFeat = LyricsQueryNormalizer.stripFeaturing(query.title)
            val cleanArtistNoFeat = LyricsQueryNormalizer.stripFeaturing(query.artist)

            val candidates = mutableListOf<LrclibTrackDto>()
            val structuredResp = api.searchTracks(
                trackName = cleanTitleNoFeat.ifBlank { query.title },
                artistName = cleanArtistNoFeat.ifBlank { query.artist }.takeIf { it.isNotBlank() }
            )
            if (structuredResp.isSuccessful) {
                structuredResp.body()?.let { candidates.addAll(it) }
            }

            // 3. Skip redundant free-text /api/search?q= on low-bandwidth/data-saver unless explicitly forced
            if (candidates.isEmpty() && (!lowBandwidth || forceRefresh)) {
                val combinedQ = listOf(cleanTitleNoFeat.ifBlank { query.title }, cleanArtistNoFeat)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                val qResp = api.searchTracks(query = combinedQ)
                if (qResp.isSuccessful) {
                    qResp.body()?.let { candidates.addAll(it) }
                }
            }

            val best = selectBestMatch(candidates, query)
            val chosenRaw = best?.syncedLyrics?.takeIf { it.isNotBlank() }
                ?: best?.plainLyrics?.takeIf { it.isNotBlank() }

            if (chosenRaw != null) {
                val isSynced = !best?.syncedLyrics.isNullOrBlank()
                notFoundCache.remove(track.uriString)
                musicRepository.saveTrackLyrics(track.uriString, chosenRaw, defaultOffsetMs)
                OnlineLyricsResult.Found(
                    rawLyrics = chosenRaw,
                    isSynced = isSynced,
                    sourceLabel = buildSourceLabel(isSynced = isSynced, lowBandwidth = lowBandwidth)
                )
            } else {
                notFoundCache[track.uriString] = System.currentTimeMillis()
                OnlineLyricsResult.NotFound
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (!connectivity.isCurrentlyOnline()) {
                OnlineLyricsResult.Offline
            } else {
                OnlineLyricsResult.Error(t.message)
            }
        }
    }

    private fun buildSourceLabel(isSynced: Boolean, lowBandwidth: Boolean): String = when {
        lowBandwidth -> "LRCLIB • Low Data"
        isSynced -> "LRCLIB • Synced"
        else -> "LRCLIB"
    }

    internal fun selectBestMatch(
        candidates: List<LrclibTrackDto>,
        query: NormalizedLyricsQuery
    ): LrclibTrackDto? {
        if (candidates.isEmpty()) return null
        val targetDuration = query.durationSec?.toDouble()
        val normTitle = query.title.lowercase()
        val normArtist = query.artist.lowercase()

        return candidates
            .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
            .maxByOrNull { dto ->
                var score = 0
                if (!dto.syncedLyrics.isNullOrBlank()) score += 1000
                if (!dto.plainLyrics.isNullOrBlank()) score += 200

                val dtoDur = dto.duration
                if (targetDuration != null && dtoDur != null) {
                    val diff = abs(targetDuration - dtoDur)
                    score += when {
                        diff <= 3.0 -> 200
                        diff <= 8.0 -> 120
                        diff <= 15.0 -> 50
                        diff > 45.0 -> -150
                        else -> 0
                    }
                }

                val dtoTitle = dto.trackName.orEmpty().lowercase()
                val dtoArtist = dto.artistName.orEmpty().lowercase()
                if (dtoTitle == normTitle) score += 120
                else if (dtoTitle.contains(normTitle) || normTitle.contains(dtoTitle)) score += 60

                if (normArtist.isNotBlank()) {
                    if (dtoArtist == normArtist) score += 100
                    else if (dtoArtist.contains(normArtist) || normArtist.contains(dtoArtist)) score += 50
                }
                score
            }
    }

    companion object {
        private const val NOT_FOUND_TTL_FAST_MS = 30L * 60L * 1000L
        private const val NOT_FOUND_TTL_LOW_BW_MS = 2L * 60L * 60L * 1000L
    }
}
