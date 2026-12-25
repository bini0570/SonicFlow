package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTrackEntities>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxTrackPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(track: PlaylistTrackEntity)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTracksOrdered(playlistId: Long): List<PlaylistTrackEntity>

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(tracks: List<PlaylistTrackEntity>)

    @Transaction
    suspend fun replacePlaylistTrackOrder(playlistId: Long, reordered: List<PlaylistTrackEntity>) {
        clearPlaylistTracks(playlistId)
        val indexed = reordered.mapIndexed { idx, item -> item.copy(entryId = 0L, position = idx) }
        insertPlaylistTracks(indexed)
    }

    @Transaction
    suspend fun removeTrackFromPlaylistAt(playlistId: Long, index: Int) {
        val current = getPlaylistTracksOrdered(playlistId).toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            replacePlaylistTrackOrder(playlistId, current)
        }
    }

    @Transaction
    suspend fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        val current = getPlaylistTracksOrdered(playlistId).toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            replacePlaylistTrackOrder(playlistId, current)
        }
    }

    @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 50")
    fun observeRecentlyPlayed(): Flow<List<RecentlyPlayedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyPlayed(entry: RecentlyPlayedEntity)

    @Query("DELETE FROM recently_played WHERE trackUri NOT IN (SELECT trackUri FROM recently_played ORDER BY playedAt DESC LIMIT 50)")
    suspend fun trimRecentlyPlayed()

    @Query("SELECT * FROM track_lyrics WHERE trackUri = :trackUri LIMIT 1")
    fun observeLyrics(trackUri: String): Flow<TrackLyricsEntity?>

    @Query("SELECT * FROM track_lyrics WHERE trackUri = :trackUri LIMIT 1")
    suspend fun getLyrics(trackUri: String): TrackLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(entity: TrackLyricsEntity)

    @Query("DELETE FROM track_lyrics WHERE trackUri = :trackUri")
    suspend fun deleteLyrics(trackUri: String)

    @Query("SELECT COUNT(*) FROM track_lyrics")
    fun countCachedLyrics(): Flow<Int>

    @Query("DELETE FROM track_lyrics")
    suspend fun deleteAllLyrics()

    @Query("SELECT COALESCE(SUM(LENGTH(rawLyrics)), 0) FROM track_lyrics")
    suspend fun getTotalLyricsBytes(): Long
}
