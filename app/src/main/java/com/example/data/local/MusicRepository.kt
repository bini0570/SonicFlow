package com.example.data.local

import com.example.model.AudioTrack
import com.example.model.Playlist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepository(private val musicDao: MusicDao) {

    val playlists: Flow<List<Playlist>> = musicDao.observePlaylistsWithTracks()
        .map { list -> list.map { it.toDomain() } }

    val recentlyPlayed: Flow<List<AudioTrack>> = musicDao.observeRecentlyPlayed()
        .map { list -> list.map { it.toAudioTrack() } }

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return musicDao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            musicDao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        musicDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: AudioTrack) {
        val nextPos = musicDao.getMaxTrackPosition(playlistId) + 1
        musicDao.insertPlaylistTrack(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = track.id,
                trackUri = track.uriString,
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumId = track.albumId,
                durationMs = track.durationMs,
                artworkUri = track.artworkUriString,
                position = nextPos
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, index: Int) {
        musicDao.removeTrackFromPlaylistAt(playlistId, index)
    }

    suspend fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        musicDao.moveTrackInPlaylist(playlistId, fromIndex, toIndex)
    }

    suspend fun recordRecentlyPlayed(track: AudioTrack) {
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
                playedAt = System.currentTimeMillis()
            )
        )
        musicDao.trimRecentlyPlayed()
    }

    fun observeTrackLyrics(trackUri: String): Flow<TrackLyricsEntity?> =
        musicDao.observeLyrics(trackUri)

    suspend fun getTrackLyrics(trackUri: String): TrackLyricsEntity? =
        musicDao.getLyrics(trackUri)

    suspend fun saveTrackLyrics(trackUri: String, rawLyrics: String, offsetMs: Long) {
        musicDao.upsertLyrics(
            TrackLyricsEntity(
                trackUri = trackUri,
                rawLyrics = rawLyrics,
                offsetMs = offsetMs,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateLyricsOffset(trackUri: String, offsetMs: Long) {
        val existing = musicDao.getLyrics(trackUri)
        if (existing != null) {
            musicDao.upsertLyrics(existing.copy(offsetMs = offsetMs, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteTrackLyrics(trackUri: String) {
        musicDao.deleteLyrics(trackUri)
    }

    fun countCachedLyrics(): Flow<Int> =
        musicDao.countCachedLyrics()

    suspend fun deleteAllLyrics() {
        musicDao.deleteAllLyrics()
    }

    suspend fun getTotalLyricsBytes(): Long =
        musicDao.getTotalLyricsBytes()
}
