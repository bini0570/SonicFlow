package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 50")
    fun observeRecentlyPlayed(): Flow<List<RecentlyPlayedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyPlayed(entry: RecentlyPlayedEntity)

    @Query("DELETE FROM recently_played WHERE trackUri NOT IN (SELECT trackUri FROM recently_played ORDER BY playedAt DESC LIMIT 50)")
    suspend fun trimRecentlyPlayed()

    @Query("SELECT * FROM track_play_stats WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedAt DESC LIMIT 30")
    fun observeMostPlayed(): Flow<List<TrackPlayStatsEntity>>

    @Query("SELECT * FROM track_play_stats WHERE trackUri = :trackUri LIMIT 1")
    suspend fun getPlayStats(trackUri: String): TrackPlayStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayStats(entry: TrackPlayStatsEntity)

    @Transaction
    suspend fun incrementPlayCount(
        trackUri: String,
        trackId: Long,
        title: String,
        artist: String,
        album: String,
        albumId: Long,
        durationMs: Long,
        artworkUri: String?,
        nowMs: Long
    ) {
        val existing = getPlayStats(trackUri)
        val nextCount = (existing?.playCount ?: 0) + 1
        upsertPlayStats(
            TrackPlayStatsEntity(
                trackUri = trackUri,
                trackId = trackId,
                title = title,
                artist = artist,
                album = album,
                albumId = albumId,
                durationMs = durationMs,
                artworkUri = artworkUri,
                playCount = nextCount,
                lastPlayedAt = nowMs
            )
        )
    }
}
