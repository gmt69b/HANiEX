package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import android.util.Base64
import org.json.JSONObject

/** Pure page parsing for the PornHoarder gateway and stream hosts. */
object PornHoarderExtractors {

    private const val PACKED_MARKER = "eval(function(p,a,c,k,e,"
    private val IFRAME_REGEX = Regex(
        """<iframe[^>]+src=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val MIXDROP_WURL = Regex("""MDCore\.wurl\s*=\s*["']([^"']+)["']""")
    private val LULU_FILE = Regex(
        """file\s*:\s*["']((?:https?:)?//[^"']+\.m3u8[^"']*)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val STREAMTAPE_REGEX = Regex(
        """getElementById\('(?:robotlink|ideoooolink|norobotlink)'\)\.innerHTML\s*=\s*'([^']*)'\s*\+\s*\('([^']*)'\)((?:\.substring\(\d+\))*)"""
    )
    private val STREAMTAPE_SUBSTRING = Regex("""substring\((\d+)\)""")
    private val SEEN_SRC = Regex(""""src"\s*:\s*"(https?://[^"]+)"""")
    private val VOE_REDIRECT = Regex("""window\.location\.href\s*=\s*['"](https?://[^'"]+)['"]""")
    private val VOE_BLOB = Regex(
        """<script[^>]*type=["']application/json["'][^>]*>\s*\[?\s*"([A-Za-z0-9+/=\-_@^~%!?*&#$]+)"\s*\]?\s*</script>""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val META_CONTENT = Regex("""<meta\s+name=["']([^"']+)["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val DATA_BASE = Regex("""data-base=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
    private val DOOD_PASS_REGEX = Regex("""/pass_md5/[A-Za-z0-9_\-/]+""")
    private val DOOD_TOKEN_REGEX = Regex("""[?&]token=([A-Za-z0-9]+)""")
    private val FLYFILE_CODE = Regex("""/embed/([A-Za-z0-9_-]+)""")
    private val FILE_FIELD_REGEX = Regex(
        """(?:file|src|source|url|video_url|contentUrl)["']?\s*[:=]\s*["'](https?://[^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val MEDIA_URL_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8|webm)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )

    private val IGNORED_IFRAME_HOSTS = listOf(
        "doubleclick", "googlesyndication", "exoclick", "juicyads", "trafficjunky",
        "magsrv", "pemsrv", "wpadmngr", "cloudflare", "google.com", "youtube.com",
    )

    private val VOE_MARKERS = listOf("@$", "^^", "~@", "%?", "*~", "!!", "#&")

    private data class ParsedString(val value: String, val end: Int)

    /**
     * Parses packed JavaScript manually instead of with a regex. Long packer payloads
     * (LuluStream pages can carry several KB) overflow the regex engine's stack when matched
     * with nested quantified groups such as `(?:[^'\\]|\\.)*`.
     */
    fun unpackAll(html: String): List<String> {
        val results = mutableListOf<String>()
        var from = 0
        while (from < html.length) {
            val marker = html.indexOf(PACKED_MARKER, from)
            if (marker < 0) break
            val parsed = runCatching { parsePacked(html, marker) }.getOrNull()
            if (parsed != null) {
                results.add(parsed.first)
                from = parsed.second
            } else {
                from = marker + PACKED_MARKER.length
            }
        }
        return results
    }

    private fun parsePacked(html: String, marker: Int): Pair<String, Int>? {
        val bodyEnd = html.indexOf("}('", marker)
        if (bodyEnd < 0) return null
        var cursor = bodyEnd + 2
        val payload = parseJsString(html, cursor, '\'') ?: return null
        cursor = skipPackedSpace(html, payload.end)
        if (html.getOrNull(cursor) != ',') return null
        cursor++

        val radixStart = skipPackedSpace(html, cursor)
        var radixEnd = radixStart
        while (html.getOrNull(radixEnd)?.isDigit() == true) radixEnd++
        val radix = html.substring(radixStart, radixEnd).toIntOrNull() ?: return null
        if (radix !in 2..62) return null
        cursor = skipPackedSpace(html, radixEnd)
        if (html.getOrNull(cursor) != ',') return null
        cursor++

        val countStart = skipPackedSpace(html, cursor)
        var countEnd = countStart
        while (html.getOrNull(countEnd)?.isDigit() == true) countEnd++
        html.substring(countStart, countEnd).toIntOrNull() ?: return null
        cursor = skipPackedSpace(html, countEnd)
        if (html.getOrNull(cursor) != ',') return null
        cursor = skipPackedSpace(html, cursor + 1)

        val quote = html.getOrNull(cursor) ?: return null
        if (quote != '\'' && quote != '"') return null
        val words = parseJsString(html, cursor, quote) ?: return null
        cursor = skipPackedSpace(html, words.end)
        if (!html.startsWith(".split(", cursor)) return null
        val unpacked = unpack(payload.value, radix, words.value.split('|'))
        return unpacked to cursor
    }

    private fun parseJsString(text: String, start: Int, quote: Char): ParsedString? {
        if (text.getOrNull(start) != quote) return null
        val out = StringBuilder()
        var i = start + 1
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                val next = text[i + 1]
                if (next == quote || next == '\\') out.append(next)
                else out.append(c).append(next)
                i += 2
                continue
            }
            if (c == quote) return ParsedString(out.toString(), i + 1)
            out.append(c)
            i++
        }
        return null
    }

    private fun skipPackedSpace(text: String, start: Int): Int {
        var i = start
        while (i < text.length && text[i].isWhitespace()) i++
        return i
    }

    private fun unpack(payload: String, radix: Int, words: List<String>): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        fun decode(word: String): Int {
            var n = 0
            for (ch in word) {
                val d = alphabet.indexOf(ch)
                if (d < 0 || d >= radix) return -1
                n = n * radix + d
            }
            return n
        }
        fun isTokenChar(c: Char): Boolean =
            c in '0'..'9' || c in 'a'..'z' || c in 'A'..'Z' || c == '_'

        val out = StringBuilder(payload.length)
        var i = 0
        while (i < payload.length) {
            if (!isTokenChar(payload[i])) {
                out.append(payload[i])
                i++
                continue
            }
            val start = i
            while (i < payload.length && isTokenChar(payload[i])) i++
            val token = payload.substring(start, i)
            val index = decode(token)
            if (index in words.indices && words[index].isNotEmpty()) out.append(words[index])
            else out.append(token)
        }
        return out.toString()
    }

    /** Main host iframe embedded by the gateway player response. */
    fun gatewayEmbedUrl(html: String): String? {
        val srcs = IFRAME_REGEX.findAll(html).map { it.groupValues[1].trim() }.toList()
        return srcs.firstOrNull { src ->
            src.startsWith("http") && IGNORED_IFRAME_HOSTS.none { src.contains(it, ignoreCase = true) }
        }?.let { raw ->
            if (raw.startsWith("//")) "https:$raw" else raw
        }
    }

    fun streamtape(html: String, origin: String): String? {
        val match = STREAMTAPE_REGEX.findAll(html).lastOrNull() ?: return null
        val (prefix, inner, subs) = match.destructured
        var tail = inner
        STREAMTAPE_SUBSTRING.findAll(subs).forEach { tail = tail.drop(it.groupValues[1].toInt()) }
        val path = prefix + tail
        return when {
            path.startsWith("//") -> "https:$path"
            path.startsWith("http") -> path
            path.isBlank() -> null
            else -> "$origin/${path.trimStart('/')}"
        }
    }

    fun mixdrop(html: String): String? {
        val texts = listOf(html) + unpackAll(html)
        for (text in texts) {
            val url = MIXDROP_WURL.find(text)?.groupValues?.get(1)?.trim().orEmpty()
            if (url.isBlank()) continue
            return if (url.startsWith("//")) "https:$url" else url
        }
        return null
    }

    fun lulu(html: String): String? {
        val texts = listOf(html) + unpackAll(html)
        for (raw in texts) {
            val text = raw
                .replace("\\/", "/")
                .replace("\\u0026", "&", ignoreCase = true)
                .replace("\\u002f", "/", ignoreCase = true)
                .replace("&amp;", "&")
                .replace("&#038;", "&")
                .replace("&#38;", "&")
            val url = LULU_FILE.find(text)?.groupValues?.get(1)?.trim().orEmpty()
            if (url.isNotBlank()) {
                return if (url.startsWith("//")) "https:$url" else url
            }
        }
        return null
    }

    fun seen(html: String): String? = SEEN_SRC.find(html)?.groupValues?.get(1)

    fun voeRedirect(html: String): String? = VOE_REDIRECT.find(html)?.groupValues?.get(1)

    /** Decodes VOE's rot13 + marker-stripped + second base64 + char-shift payload. */
    fun voeConfig(html: String): JSONObject? {
        val encoded = VOE_BLOB.find(html)?.groupValues?.get(1)?.trim() ?: return null
        val rot13 = buildString {
            for (c in encoded) {
                append(
                    when (c) {
                        in 'a'..'z' -> 'a' + (c - 'a' + 13) % 26
                        in 'A'..'Z' -> 'A' + (c - 'A' + 13) % 26
                        else -> c
                    }
                )
            }
        }
        var cleaned = rot13
        for (marker in VOE_MARKERS) cleaned = cleaned.replace(marker, "")
        val first = runCatching {
            String(Base64.decode(cleaned + "=".repeat((4 - cleaned.length % 4) % 4), Base64.DEFAULT), Charsets.UTF_8)
        }.getOrNull() ?: return null
        val shifted = buildString {
            for (c in first) append((c.code - 3).toChar())
        }.reversed()
        val second = runCatching {
            String(Base64.decode(shifted + "=".repeat((4 - shifted.length % 4) % 4), Base64.DEFAULT), Charsets.UTF_8)
        }.getOrNull() ?: return null
        return runCatching { JSONObject(second) }.getOrNull()
    }

    fun voeStreams(html: String): List<String> {
        val config = voeConfig(html) ?: return emptyList()
        val urls = mutableListOf<String>()
        config.optString("source").takeIf { it.startsWith("http") }?.let(urls::add)
        config.optJSONArray("fallback")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.optString("file")?.takeIf { it.startsWith("http") }?.let(urls::add)
            }
        }
        return urls.distinct()
    }

    fun flyfileCode(url: String): String? = FLYFILE_CODE.find(url)?.groupValues?.get(1)

    data class VinovoMeta(val token: String, val fileCode: String, val base: String)

    fun vinovoMeta(html: String): VinovoMeta? {
        val meta = HashMap<String, String>()
        META_CONTENT.findAll(html).forEach { meta[it.groupValues[1].lowercase()] = it.groupValues[2] }
        val token = meta["token"].orEmpty()
        val code = meta["file_code"].orEmpty()
        val base = DATA_BASE.find(html)?.groupValues?.get(1)?.trim().orEmpty()
        if (token.isBlank() || code.isBlank() || base.isBlank()) return null
        return VinovoMeta(token, code, base)
    }

    fun doodPass(html: String): String? = DOOD_PASS_REGEX.find(html)?.value

    fun doodToken(html: String): String? = DOOD_TOKEN_REGEX.find(html)?.groupValues?.get(1)

    /** Extracts direct media URLs from raw/unpacked host pages (streamwish, filemoon, vidnest, ...). */
    fun mediaUrls(html: String, ignoredHosts: List<String>, baseUrl: String): List<String> {
        val texts = listOf(html) + unpackAll(html)
        val urls = LinkedHashSet<String>()
        texts.forEach { raw ->
            val text = raw
                .replace("\\/", "/")
                .replace("\\u0026", "&", ignoreCase = true)
                .replace("\\u002f", "/", ignoreCase = true)
                .replace("&amp;", "&")
                .replace("&#038;", "&")
                .replace("&#38;", "&")
            MEDIA_URL_REGEX.findAll(text).forEach { urls.add(it.value) }
            FILE_FIELD_REGEX.findAll(text).forEach { m ->
                val value = m.groupValues[1].trim()
                if (value.startsWith("http")) urls.add(value)
            }
        }
        return urls.filter { url ->
            val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
            val lower = url.lowercase()
            val looksLikeMedia = lower.contains(".m3u8") || lower.contains(".mp4") ||
                lower.contains(".webm") || lower.contains("/hls/") || lower.contains("/stream/") ||
                lower.contains("/master")
            ignoredHosts.none { url.contains(it, true) } &&
                ignoredHosts.none { host.contains(it) } &&
                looksLikeMedia
        }
    }

    fun hostLabel(host: String): String {
        val h = host.lowercase()
        return when {
            h.contains("streamtape") -> "Streamtape"
            h.contains("lulu") || h.contains("lplaygo") || h.contains("luplaylu") -> "LuluStream"
            h.contains("dood") || h.contains("playmogo") || h.contains("dsvplay") -> "DoodStream"
            h.contains("voe") -> "VOE"
            h.contains("filemoon") -> "Filemoon"
            h.contains("streamwish") || h.contains("hgcloud") || h.contains("awish") -> "StreamWish"
            h.contains("vidhide") -> "VidHide"
            h.contains("vidguard") -> "VidGuard"
            h.contains("vidnest") || h.contains("vidnext") -> "Vidnest"
            h.contains("bigwarp") || h.contains("smallwarp") -> "BigWarp"
            h.contains("netu") || h.contains("dirtyvideo") -> "Netu"
            h.contains("veev") -> "Veev"
            h.contains("mixdrop") -> "MixDrop"
            h.contains("flyfile") -> "FlyFile"
            else -> host.removePrefix("www.").substringBefore('.')
                .replaceFirstChar { it.uppercase() }
        }
    }
}
