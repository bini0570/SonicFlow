package com.example.data.local

import com.example.model.AudioTrack
import com.example.model.MostPlayedTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepository(private val musicDao: MusicDao) {

    val recentlyPlayed: Flow<List<AudioTrack>> = musicDao.observeRecentlyPlayed()
        .map { list ->
            list.filter { it.trackUri.isNotBlank() }.map { it.toAudioTrack() }
        }

    val mostPlayed: Flow<List<MostPlayedTrack>> = musicDao.observeMostPlayed()
        .map { list ->
            list.filter { it.trackUri.isNotBlank() }.map { it.toMostPlayedTrack() }
        }

    suspend fun recordTrackPlayed(track: AudioTrack) {
        if (track.uriString.isBlank()) return
        val now = System.currentTimeMillis()
        musicDao.upsertRecentlyPlayed(
            RecentlyPlayedEntity(
                trackUri = track.uriString,
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumId = track.albumId,
                durationMs = track.durationMs,
                artworkUri = track.artworkUriString,
                playedAt = now
            )
        )
        musicDao.trimRecentlyPlayed()
        musicDao.incrementPlayCount(
            trackUri = track.uriString,
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            albumId = track.albumId,
            durationMs = track.durationMs,
            artworkUri = track.artworkUriString,
            nowMs = now
        )
    }
}
