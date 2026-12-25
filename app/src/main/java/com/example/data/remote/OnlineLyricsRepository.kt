package com.example.data.remote

import com.example.data.local.MusicRepository
import com.example.model.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    suspend fun fetchAndCacheLyrics(
        track: AudioTrack,
        defaultOffsetMs: Long = 0L
    ): OnlineLyricsResult = withContext(Dispatchers.IO) {
        if (!connectivity.isCurrentlyOnline()) {
            return@withContext OnlineLyricsResult.Offline
        }

        val query = LyricsQueryNormalizer.normalize(
            rawTitle = track.title,
            rawArtist = track.artist,
            rawAlbum = track.album,
            durationMs = track.durationMs
        )
        if (query.title.isBlank()) {
            return@withContext OnlineLyricsResult.NotFound
        }

        try {
            // 1. Exact metadata match via /api/get when artist is known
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
                        musicRepository.saveTrackLyrics(track.uriString, bestText, defaultOffsetMs)
                        return@withContext OnlineLyricsResult.Found(
                            rawLyrics = bestText,
                            isSynced = isSynced,
                            sourceLabel = if (isSynced) "LRCLIB • Synced" else "LRCLIB"
                        )
                    }
                }
            }

            // 2. Structured search fallback via /api/search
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

            // 3. Free-text query fallback if structured search returned nothing
            if (candidates.isEmpty()) {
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
                musicRepository.saveTrackLyrics(track.uriString, chosenRaw, defaultOffsetMs)
                OnlineLyricsResult.Found(
                    rawLyrics = chosenRaw,
                    isSynced = isSynced,
                    sourceLabel = if (isSynced) "LRCLIB • Synced" else "LRCLIB"
                )
            } else {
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
}
