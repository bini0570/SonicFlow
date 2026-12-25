package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalMusicScanner(private val context: Context) {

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
            MediaStore.Audio.Media.DATA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projectionList.add(MediaStore.Audio.Media.GENRE)
            projectionList.add(MediaStore.Audio.Media.BITRATE)
        }
        return projectionList.toTypedArray()
    }

    private fun buildMusicSelection(): String {
        val base = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%')"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "$base AND ${MediaStore.MediaColumns.IS_PENDING} = 0"
        } else {
            base
        }
    }

    suspend fun scanDeviceMusic(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val projection = buildProjection()
        val selection = buildMusicSelection()
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                parseTracksFromCursor(cursor, albumArtBaseUri, tracks)
            }
        }
        tracks
    }

    suspend fun scanSingleAudioUri(uri: Uri): AudioTrack? = withContext(Dispatchers.IO) {
        val projection = buildProjection()
        val selection = buildMusicSelection()
        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")
        val tracks = mutableListOf<AudioTrack>()
        runCatching {
            context.contentResolver.query(
                uri,
                projection,
                selection,
                null,
                null
            )?.use { cursor ->
                parseTracksFromCursor(cursor, albumArtBaseUri, tracks)
            }
        }
        tracks.firstOrNull()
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
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
        } else -1
        val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
        } else -1
        val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
        } else -1

        if (idCol < 0) return

        while (cursor.moveToNext()) {
            val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
            val sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) {
                cursor.getLong(sizeCol).coerceAtLeast(0L)
            } else 0L
            val mimeType = if (mimeTypeCol >= 0 && !cursor.isNull(mimeTypeCol)) {
                cursor.getString(mimeTypeCol).orEmpty().trim()
            } else ""
            val rawBitrateBps = if (bitrateCol >= 0 && !cursor.isNull(bitrateCol)) {
                cursor.getLong(bitrateCol)
            } else 0L
            val bitrateKbps = if (rawBitrateBps > 0L) (rawBitrateBps / 1000L).toInt() else 0
            val isMusic = if (isMusicCol >= 0) cursor.getInt(isMusicCol) != 0 else true

            if (!isMusic && durationMs in 1L..3999L && sizeBytes < 48_000L) continue
            if (durationMs in 1L..1999L) continue

            val id = cursor.getLong(idCol)
            val title = if (titleCol >= 0) {
                cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
            } else "Unknown Track"

            val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
            val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                "Unknown Artist"
            } else rawArtist

            val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
            val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                "Unknown Album"
            } else rawAlbum

            val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
            val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
            val trackNum = if (trackCol >= 0) cursor.getInt(trackCol) else 0

            val rawDataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
            val rawRelPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
            val (folderPath, folderName) = resolveFolder(rawDataPath, rawRelPath)

            val rawGenre = if (genreCol >= 0) cursor.getString(genreCol) else null
            val genre = if (rawGenre.isNullOrBlank() || rawGenre == "<unknown>") {
                "Unknown"
            } else rawGenre.trim()

            val contentUri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                id
            )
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

    suspend fun findSidecarLrcLyrics(track: AudioTrack): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(track.uriString)
            val dataPath = if (uri.scheme == "content") {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.Audio.Media.DATA),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
            } else {
                uri.path
            }
            if (dataPath.isNullOrBlank()) return@runCatching null
            val audioFile = File(dataPath)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile ?: return@runCatching null
            val lrcFile = File(parent, "$baseName.lrc")
            if (lrcFile.exists() && lrcFile.canRead() && lrcFile.length() in 1L..512_000L) {
                lrcFile.readText(Charsets.UTF_8)
            } else null
        }.getOrNull()
    }

    suspend fun extractTrackFromUri(uri: Uri): AudioTrack? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val (rawDisplayName, sizeBytes) = queryDisplayNameAndSize(uri)
            val displayName = rawDisplayName?.substringBeforeLast('.') ?: "Local Audio"
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: displayName
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Imported Audio"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() } ?: "Unknown"
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?.trim().orEmpty()
            val bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toLongOrNull() ?: 0L
            val bitrateKbps = if (bitrateBps > 0L) (bitrateBps / 1000L).toInt() else 0

            AudioTrack(
                id = uri.toString().hashCode().toLong(),
                title = title,
                artist = artist,
                album = album,
                albumId = -1L,
                durationMs = durationMs,
                uriString = uri.toString(),
                artworkUriString = null,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                folderPath = "Imported",
                folderName = "Imported",
                genre = genre,
                sizeBytes = sizeBytes,
                mimeType = mimeType,
                bitrateKbps = bitrateKbps
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String?, Long> {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val name = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else null
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx).coerceAtLeast(0L) else 0L
                    name to size
                } else {
                    null to 0L
                }
            } ?: (null to 0L)
        }.getOrDefault(null to 0L)
    }
}
