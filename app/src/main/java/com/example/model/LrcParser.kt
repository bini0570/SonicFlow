package com.example.model

object LrcParser {

    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]+:.*]$""")

    fun parse(
        trackUri: String,
        rawText: String,
        offsetMs: Long = 0L,
        isSavedOffline: Boolean = false
    ): TrackLyrics {
        val cleaned = rawText.replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) {
            return TrackLyrics(
                trackUri = trackUri,
                rawText = "",
                lines = emptyList(),
                isSynced = false,
                offsetMs = offsetMs,
                isSavedOffline = isSavedOffline
            )
        }

        var embeddedOffset = offsetMs
        val parsedLines = mutableListOf<LyricLine>()
        var hasTimestamps = false

        cleaned.lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            if (trimmed.startsWith("[offset:", ignoreCase = true) && trimmed.endsWith("]")) {
                val valStr = trimmed.substringAfter(":").substringBefore("]").trim()
                val parsedOffset = valStr.toLongOrNull()
                if (parsedOffset != null && offsetMs == 0L) {
                    embeddedOffset = parsedOffset
                }
                return@forEach
            }
            if (metadataTagRegex.matches(trimmed)) {
                return@forEach
            }

            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                hasTimestamps = true
                val lyricText = trimmed.replace(timestampRegex, "").trim()
                val displayText = if (lyricText.isEmpty()) "•••" else lyricText
                matches.forEach { match ->
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = match.groupValues[3]
                    val msPart = when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> (fracStr.take(3).toLongOrNull() ?: 0L)
                    }
                    val totalMs = min * 60_000L + sec * 1_000L + msPart
                    parsedLines.add(LyricLine(timestampMs = totalMs, text = displayText))
                }
            } else {
                parsedLines.add(LyricLine(timestampMs = null, text = trimmed))
            }
        }

        val ordered = if (hasTimestamps) {
            parsedLines.sortedBy { it.timestampMs ?: Long.MAX_VALUE }
        } else {
            parsedLines
        }

        return TrackLyrics(
            trackUri = trackUri,
            rawText = cleaned,
            lines = ordered,
            isSynced = hasTimestamps,
            offsetMs = embeddedOffset,
            isSavedOffline = isSavedOffline
        )
    }

    fun activeLineIndex(
        lyrics: TrackLyrics?,
        positionMs: Long
    ): Int {
        if (lyrics == null || !lyrics.isSynced || lyrics.lines.isEmpty()) return -1
        val adjustedPos = positionMs + lyrics.offsetMs
        var active = -1
        for (i in lyrics.lines.indices) {
            val ts = lyrics.lines[i].timestampMs ?: continue
            if (ts <= adjustedPos) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
