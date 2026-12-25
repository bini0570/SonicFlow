package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.model.AudioTrack
import com.example.model.Playlist

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0L,
    val playlistId: Long,
    val trackId: Long,
    val trackUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val artworkUri: String?,
    val position: Int
) {
    fun toAudioTrack(): AudioTrack = AudioTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        uriString = trackUri,
        artworkUriString = artworkUri
    )
}

data class PlaylistWithTrackEntities(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val tracks: List<PlaylistTrackEntity>
) {
    fun toDomain(): Playlist = Playlist(
        id = playlist.id,
        name = playlist.name,
        createdAt = playlist.createdAt,
        tracks = tracks.sortedBy { it.position }.map { it.toAudioTrack() }
    )
}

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
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        uriString = trackUri,
        artworkUriString = artworkUri
    )
}

@Entity(tableName = "track_lyrics")
data class TrackLyricsEntity(
    @PrimaryKey val trackUri: String,
    val rawLyrics: String,
    val offsetMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)
