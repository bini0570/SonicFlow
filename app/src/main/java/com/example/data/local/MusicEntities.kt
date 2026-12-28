package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AudioTrack
import com.example.model.MostPlayedTrack

@Entity(tableName = "recently_played")
data class RecentlyPlayedEntity(
    @PrimaryKey val trackUri: String,
    val trackId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val artworkUri: String?,
    val playedAt: Long = System.currentTimeMillis()
) {
    fun toAudioTrack(): AudioTrack = AudioTrack(
        id = trackId,
        title = title.ifBlank { "Unknown Track" },
        artist = artist.ifBlank { "Unknown Artist" },
        album = album.ifBlank { "Unknown Album" },
        albumId = albumId,
        durationMs = durationMs.coerceAtLeast(0L),
        uriString = trackUri,
        artworkUriString = artworkUri
    )
}

@Entity(tableName = "track_play_stats")
data class TrackPlayStatsEntity(
    @PrimaryKey val trackUri: String,
    val trackId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val artworkUri: String?,
    val playCount: Int = 1,
    val lastPlayedAt: Long = System.currentTimeMillis()
) {
    fun toMostPlayedTrack(): MostPlayedTrack = MostPlayedTrack(
        track = AudioTrack(
            id = trackId,
            title = title.ifBlank { "Unknown Track" },
            artist = artist.ifBlank { "Unknown Artist" },
            album = album.ifBlank { "Unknown Album" },
            albumId = albumId,
            durationMs = durationMs.coerceAtLeast(0L),
            uriString = trackUri,
            artworkUriString = artworkUri
        ),
        playCount = playCount.coerceAtLeast(1)
    )
}
