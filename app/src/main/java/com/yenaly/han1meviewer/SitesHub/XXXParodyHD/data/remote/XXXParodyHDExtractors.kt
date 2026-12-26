package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import android.util.Base64
import org.json.JSONObject

/** Pure page parsing for the HLM stream hosts. */
object XXXParodyHDExtractors {

    private val PACKED_REGEX = Regex(
        """eval\(function\(p,a,c,k,e,d\)\{.*?\}\('((?:[^'\\]|\\.)*)',(\d+),(\d+),'((?:[^'\\]|\\.)*)'\.split\('\|'\)\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val MIXDROP_WURL = Regex("""MDCore\.wurl\s*=\s*["']([^"']+)["']""")
    private val LULU_FILE = Regex("""file\s*:\s*["'](https?://[^"']+\.m3u8[^"']*)["']""")
    private val SEEN_SRC = Regex(""""src"\s*:\s*"(https?://[^"]+)"""")
    private val VOE_REDIRECT = Regex("""window\.location\.href\s*=\s*['"](https?://[^'"]+)['"]""")
    private val VOE_BLOB = Regex(
        """<script[^>]*type=["']application/json["'][^>]*>\s*\[?\s*"([A-Za-z0-9+/=\-_@^~%!?&#$]+)"\s*\]?\s*</script>""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val META_CONTENT = Regex("""<meta\s+name=["']([^"']+)["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val DATA_BASE = Regex("""data-base=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
    private val DOOD_PASS_REGEX = Regex("""/pass_md5/[A-Za-z0-9_\-/]+""")
    private val FLYFILE_CODE = Regex("""/embed/([A-Za-z0-9_-]+)""")

    private val VOE_MARKERS = listOf("@$", "^^", "~@", "%?", "*~", "!!", "#&")

    fun unpackAll(html: String): List<String> =
        PACKED_REGEX.findAll(html).mapNotNull { m ->
            runCatching {
                unpack(
                    payload = m.groupValues[1].replace("\\'", "'").replace("\\\\", "\\"),
                    radix = m.groupValues[2].toInt(),
                    words = m.groupValues[4].split('|'),
                )
            }.getOrNull()
        }.toList()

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
        return Regex("""\b\w+\b""").replace(payload) { m ->
            val index = decode(m.value)
            if (index in words.indices && words[index].isNotEmpty()) words[index] else m.value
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
        for (text in texts) {
            val url = LULU_FILE.find(text)?.groupValues?.get(1)?.trim().orEmpty()
            if (url.isNotBlank()) return url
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
}
