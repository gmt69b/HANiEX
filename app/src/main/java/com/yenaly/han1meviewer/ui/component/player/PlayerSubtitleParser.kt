package com.yenaly.han1meviewer.ui.component.player

import android.content.Context
import android.net.Uri
import java.io.File

data class TimedCue(val startMs: Long, val endMs: Long, val text: String)

private val CUE_TIME = Regex("""(?:(\d+):)?(\d{1,2}):(\d{2})[,.](\d{1,3})""")
private val TAGS = Regex("""<[^>]*>|\{\\[^}]*\}""")
private const val MAX_SUBTITLE_BYTES = 8 * 1024 * 1024

/** Reads an SRT, WebVTT or ASS/SSA file. Returns an empty list if nothing usable is found. */
fun readSubtitleFile(context: Context, uri: Uri): List<TimedCue> = runCatching {
    val stream = if (uri.scheme == "file") {
        File(uri.path.orEmpty()).inputStream()
    } else {
        context.contentResolver.openInputStream(uri)
    } ?: return emptyList()
    val bytes = stream.use { it.readNBytesCompat(MAX_SUBTITLE_BYTES) }
    val utf16 = bytes.size > 1 &&
        ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) ||
            (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()))
    val text = String(bytes, if (utf16) Charsets.UTF_16 else Charsets.UTF_8).removePrefix("\uFEFF")
    parseSubtitles(text)
}.getOrDefault(emptyList())

private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private fun timeMs(match: MatchResult): Long {
    val (h, m, s, fraction) = match.destructured
    return (h.toLongOrNull() ?: 0L) * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1_000 +
        fraction.padEnd(3, '0').toLong()
}

fun parseSubtitles(content: String): List<TimedCue> {
    val lines = content.lines().map { it.trimEnd('\r') }
    val cues = mutableListOf<TimedCue>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i++]
        if (line.startsWith("Dialogue:")) {
            val parts = line.removePrefix("Dialogue:").split(",", limit = 10)
            if (parts.size < 10) continue
            val start = CUE_TIME.find(parts[1]) ?: continue
            val end = CUE_TIME.find(parts[2]) ?: continue
            val text = parts[9].replace("\\N", "\n").replace("\\n", "\n").replace(TAGS, "").trim()
            if (text.isNotEmpty()) cues += TimedCue(timeMs(start), timeMs(end), text)
        } else if ("-->" in line) {
            val times = CUE_TIME.findAll(line).take(2).toList()
            if (times.size < 2) continue
            val text = mutableListOf<String>()
            while (i < lines.size && lines[i].isNotBlank()) text += lines[i++]
            val joined = text.joinToString("\n").replace(TAGS, "").trim()
            if (joined.isNotEmpty()) cues += TimedCue(timeMs(times[0]), timeMs(times[1]), joined)
        }
    }
    return cues.sortedBy { it.startMs }
}

/** Cues must be sorted by start time. */
fun cueTextAt(cues: List<TimedCue>, positionMs: Long): String {
    var low = 0
    var high = cues.size - 1
    var last = -1
    while (low <= high) {
        val mid = (low + high) / 2
        if (cues[mid].startMs <= positionMs) {
            last = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    if (last < 0) return ""
    // Look back a few entries for lines that overlap (common in ASS files).
    return (maxOf(0, last - 4)..last).map { cues[it] }
        .filter { positionMs <= it.endMs }
        .joinToString("\n") { it.text }
}
