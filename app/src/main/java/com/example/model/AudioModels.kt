package com.example.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.ln

@Immutable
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
    val uri: Uri
        get() = Uri.parse(uriString)

    val artworkUri: Uri?
        get() = artworkUriString?.let(Uri::parse)
}

@Immutable
data class FolderGroup(
    val path: String,
    val name: String,
    val tracks: List<AudioTrack>,
    val artworkUriString: String?
) {
    val artworkUri: Uri?
        get() = artworkUriString?.let(Uri::parse)
}

@Immutable
data class MostPlayedTrack(
    val track: AudioTrack,
    val playCount: Int
)

enum class LibrarySortOption(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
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
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun speedToSemitones(speed: Float): Float {
    if (speed <= 0f) return 0f
    return (12.0 * (ln(speed.toDouble()) / ln(2.0))).toFloat()
}
