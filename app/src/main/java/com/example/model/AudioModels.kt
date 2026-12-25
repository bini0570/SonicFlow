package com.example.model

import kotlin.math.ln

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uriString: String,
    val artworkUriString: String?,
    val dateAddedSec: Long = 0L,
    val trackNumber: Int = 0,
    val folderPath: String = "",
    val folderName: String = "Music",
    val genre: String = "Unknown",
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    val bitrateKbps: Int = 0
) {
    val qualityBadge: String?
        get() {
            val mime = mimeType.lowercase()
            val fmt = when {
                mime.contains("flac") -> "FLAC"
                mime.contains("wav") || mime.contains("x-wav") -> "WAV"
                mime.contains("alac") -> "ALAC"
                mime.contains("opus") -> "OPUS"
                mime.contains("ogg") || mime.contains("vorbis") -> "OGG"
                mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "AAC"
                mime.contains("mpeg") || mime.contains("mp3") -> "MP3"
                else -> {
                    val path = uriString.lowercase()
                    when {
                        path.endsWith(".flac") -> "FLAC"
                        path.endsWith(".wav") -> "WAV"
                        path.endsWith(".m4a") -> "AAC"
                        path.endsWith(".opus") -> "OPUS"
                        path.endsWith(".ogg") -> "OGG"
                        path.endsWith(".mp3") -> "MP3"
                        else -> null
                    }
                }
            }
            val effectiveBitrate = if (bitrateKbps > 0) {
                bitrateKbps
            } else if (sizeBytes > 0L && durationMs > 1000L) {
                ((sizeBytes * 8L) / durationMs).toInt().takeIf { it in 32..3200 } ?: 0
            } else 0

            return when {
                fmt == "FLAC" || fmt == "WAV" || fmt == "ALAC" -> fmt
                fmt != null && effectiveBitrate in 32..512 -> "$fmt • ${effectiveBitrate}k"
                fmt != null -> fmt
                else -> null
            }
        }
}

data class AlbumGroup(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUriString: String?,
    val tracks: List<AudioTrack>
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
}

data class ArtistGroup(
    val name: String,
    val albumCount: Int,
    val tracks: List<AudioTrack>,
    val artworkUriString: String?
)

data class FolderGroup(
    val path: String,
    val name: String,
    val tracks: List<AudioTrack>,
    val artworkUriString: String?
)

data class GenreGroup(
    val name: String,
    val tracks: List<AudioTrack>,
    val artworkUriString: String?
)

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val tracks: List<AudioTrack> = emptyList()
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
}

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

data class TrackLyrics(
    val trackUri: String,
    val rawText: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val offsetMs: Long = 0L,
    val isSavedOffline: Boolean = false
)

enum class LyricsLookupStatus {
    IDLE,
    FETCHING_ONLINE,
    RETRYING_SLOW_NETWORK,
    LOADED,
    OFFLINE_UNAVAILABLE,
    NOT_FOUND,
    ERROR
}

data class LyricsUiState(
    val trackUri: String = "",
    val trackTitle: String = "",
    val trackArtist: String = "",
    val lyrics: TrackLyrics? = null,
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val isLowBandwidth: Boolean = false,
    val status: LyricsLookupStatus = LyricsLookupStatus.IDLE,
    val sourceLabel: String? = null
)

enum class LibrarySubTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders"),
    GENRES("Genres")
}

enum class LibraryLayoutMode(val label: String) {
    COMPACT_LIST("Compact list"),
    GRID("Grid"),
    LARGE_ARTWORK("Large artwork")
}

enum class LibrarySortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DURATION("Duration"),
    RECENTLY_ADDED("Recently Added")
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

fun formatTotalDuration(ms: Long): String {
    if (ms <= 0L) return "0 min"
    val totalMin = (ms / 60_000L).coerceAtLeast(1L)
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hours > 0L && mins > 0L -> "$hours hr $mins min"
        hours > 0L -> "$hours hr"
        else -> "$totalMin min"
    }
}

fun speedToSemitones(speed: Float): Float {
    if (speed <= 0f) return 0f
    return (12.0 * (ln(speed.toDouble()) / ln(2.0))).toFloat()
}
