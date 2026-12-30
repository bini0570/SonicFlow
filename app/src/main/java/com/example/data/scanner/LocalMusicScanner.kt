package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.model.AudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalMusicScanner(private val context: Context) {

    private fun musicCollectionUri(): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
    }

    private fun buildProjection(): Array<String> {
        val projectionList = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            projectionList.add(MediaStore.Audio.Media.DATA)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList.add(MediaStore.Audio.Media.GENRE)
            projectionList.add(MediaStore.Audio.Media.BITRATE)
        }
        return projectionList.toTypedArray()
    }

    private fun buildMusicSelection(): String {
        val base = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
            "(${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%' AND " +
            "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0))"
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                "$base AND ${MediaStore.MediaColumns.IS_PENDING} = 0 AND ${MediaStore.MediaColumns.IS_TRASHED} = 0"
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                "$base AND ${MediaStore.MediaColumns.IS_PENDING} = 0"
            }
            else -> base
        }
    }

    suspend fun scanDeviceMusic(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val projection = buildProjection()
        val selection = buildMusicSelection()
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val collection = musicCollectionUri()
        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                parseTracksFromCursor(cursor, albumArtBaseUri, tracks)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: SecurityException) {
            // Permission revoked mid-scan
        } catch (_: Throwable) {
            // Guard against OEM MediaStore quirks
        }
        tracks.distinctBy { it.uriString }
    }

    private fun parseTracksFromCursor(
        cursor: android.database.Cursor,
        albumArtBaseUri: Uri,
        out: MutableList<AudioTrack>
    ) {
        val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
        val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
        val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
        val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
        val mimeTypeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
        val isMusicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
        val isRingtoneCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
        val isAlarmCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
        val isNotifCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
        val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
        } else -1
        @Suppress("DEPRECATION")
        val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        } else -1
        val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
        } else -1
        val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
        } else -1

        if (idCol < 0) return
        val baseUri = musicCollectionUri()

        while (cursor.moveToNext()) {
            try {
                val sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) {
                    cursor.getLong(sizeCol).coerceAtLeast(0L)
                } else 0L
                if (sizeBytes <= 0L) continue

                val durationMs = if (durationCol >= 0 && !cursor.isNull(durationCol)) {
                    cursor.getLong(durationCol).coerceAtLeast(0L)
                } else 0L

            val isMusic = if (isMusicCol >= 0 && !cursor.isNull(isMusicCol)) cursor.getInt(isMusicCol) != 0 else true
            val isSystemSound = (isRingtoneCol >= 0 && !cursor.isNull(isRingtoneCol) && cursor.getInt(isRingtoneCol) != 0) ||
                (isAlarmCol >= 0 && !cursor.isNull(isAlarmCol) && cursor.getInt(isAlarmCol) != 0) ||
                (isNotifCol >= 0 && !cursor.isNull(isNotifCol) && cursor.getInt(isNotifCol) != 0)
            if (isSystemSound && !isMusic) continue

            // Skip tiny notification clips / broken audio stubs
            if (!isMusic && durationMs in 1L..5999L && sizeBytes < 96_000L) continue
            if (durationMs in 1L..1999L) continue

            val mimeType = if (mimeTypeCol >= 0 && !cursor.isNull(mimeTypeCol)) {
                cursor.getString(mimeTypeCol).orEmpty().trim()
            } else ""
            val rawBitrateBps = if (bitrateCol >= 0 && !cursor.isNull(bitrateCol)) {
                cursor.getLong(bitrateCol)
            } else 0L
            val bitrateKbps = if (rawBitrateBps > 0L) (rawBitrateBps / 1000L).toInt() else 0

            val id = cursor.getLong(idCol)
            val title = if (titleCol >= 0 && !cursor.isNull(titleCol)) {
                cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
            } else "Unknown Track"

            val rawArtist = if (artistCol >= 0 && !cursor.isNull(artistCol)) cursor.getString(artistCol) else null
            val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                "Unknown Artist"
            } else rawArtist.trim()

            val rawAlbum = if (albumCol >= 0 && !cursor.isNull(albumCol)) cursor.getString(albumCol) else null
            val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                "Unknown Album"
            } else rawAlbum.trim()

            val albumId = if (albumIdCol >= 0 && !cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else -1L
            val dateAdded = if (dateAddedCol >= 0 && !cursor.isNull(dateAddedCol)) cursor.getLong(dateAddedCol) else 0L
            val trackNum = if (trackCol >= 0 && !cursor.isNull(trackCol)) cursor.getInt(trackCol) else 0

                val rawDataPath = if (dataCol >= 0 && !cursor.isNull(dataCol)) cursor.getString(dataCol) else null
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !rawDataPath.isNullOrBlank()) {
                    if (!File(rawDataPath).exists()) continue
                }
                val rawRelPath = if (relPathCol >= 0 && !cursor.isNull(relPathCol)) cursor.getString(relPathCol) else null
                val (folderPath, folderName) = resolveFolder(rawDataPath, rawRelPath)

                val rawGenre = if (genreCol >= 0 && !cursor.isNull(genreCol)) cursor.getString(genreCol) else null
                val genre = if (rawGenre.isNullOrBlank() || rawGenre == "<unknown>") {
                    "Unknown"
                } else rawGenre.trim()

                val contentUri = ContentUris.withAppendedId(baseUri, id)
                val artworkUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                } else null

                out.add(
                    AudioTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        uriString = contentUri.toString(),
                        artworkUriString = artworkUri,
                        dateAddedSec = dateAdded,
                        trackNumber = trackNum,
                        folderPath = folderPath,
                        folderName = folderName,
                        genre = genre,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType,
                        bitrateKbps = bitrateKbps
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Skip malformed MediaStore row cleanly
            }
        }
    }

    private fun resolveFolder(dataPath: String?, relativePath: String?): Pair<String, String> {
        if (!relativePath.isNullOrBlank()) {
            val clean = relativePath.trimEnd('/')
            val name = clean.substringAfterLast('/').ifBlank { "Internal Storage" }
            return clean to name
        }
        if (!dataPath.isNullOrBlank()) {
            val parent = File(dataPath).parent
            if (!parent.isNullOrBlank()) {
                val name = parent.substringAfterLast('/').ifBlank { "Internal Storage" }
                return parent to name
            }
        }
        return "Music" to "Music"
    }
}
