package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.math.BigDecimal
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Base64
import kotlin.math.ceil

internal object PerverZijaXsftk {

    private const val TAG = "PerverZijaXsftk"

    data class Boot(val id: String, val token: String)

    private val BOOT_CALL = Regex(
        """XSFTK\s*\.\s*boot\s*\(([^)]*)\)""",
        RegexOption.IGNORE_CASE,
    )
    private val QUOTED = Regex("""["'`]([^"'`]+)["'`]""")
    private val TOKEN_SHAPE = Regex("""^[0-9a-fA-F]+\.\d{6,}$""")
    private val TOKEN_ANYWHERE = Regex("""[0-9a-fA-F]{6,}\.\d{6,}""")
    private val HEIGHT = Regex("""(\d{3,4})\s*p?""")
    private val HEIGHT_IN_PATH = Regex("""/(\d{3,4})p?(?:_enc)?/""")
    private const val HLS_DATA_PREFIX = "data:application/vnd.apple.mpegurl;base64,"

    fun isGated(playerHtml: String): Boolean =
        playerHtml.contains("XSFTK", ignoreCase = true) ||
            playerHtml.contains("proto_api.php")

    fun boot(playerHtml: String, expectedId: String?): Boot? {
        val args = BOOT_CALL.findAll(playerHtml).flatMap { call ->
            QUOTED.findAll(call.groupValues[1]).map { it.groupValues[1] }
        }.toList()
        val token = args.firstOrNull { TOKEN_SHAPE.matches(it) }
            ?: TOKEN_ANYWHERE.find(playerHtml)?.value
            ?: return null
        val id = args.firstOrNull { expectedId != null && it.equals(expectedId, ignoreCase = true) }
            ?: expectedId
            ?: args.firstOrNull { it != token && it.length >= 16 && it.all { c -> c.isLetterOrDigit() } }
            ?: return null
        return Boot(id, token)
    }

    fun apiUrl(origin: String, boot: Boot, op: String): String =
        "$origin/player/proto_api.php?data=${boot.id}&op=$op" +
            "&vt=${URLEncoder.encode(boot.token, "UTF-8")}"

    private fun looksLikeJson(s: String): Boolean =
        (s.startsWith("{") && s.endsWith("}")) || (s.startsWith("[") && s.endsWith("]"))

    private fun sha256(seed: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))

    private fun xor(raw: ByteArray, key: ByteArray): ByteArray =
        ByteArray(raw.size) { i -> (raw[i].toInt() xor key[i % key.size].toInt()).toByte() }

    private fun gunzipOrNull(b: ByteArray): ByteArray? {
        if (b.size < 2 || b[0] != 0x1f.toByte() || b[1] != 0x8b.toByte()) return null
        return runCatching { java.util.zip.GZIPInputStream(b.inputStream()).use { it.readBytes() } }.getOrNull()
    }

    private fun asJson(b: ByteArray): String? {
        val text = String(b, Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (looksLikeJson(text)) return text
        val unzipped = gunzipOrNull(b) ?: return null
        return String(unzipped, Charsets.UTF_8).removePrefix("\uFEFF").trim().takeIf(::looksLikeJson)
    }

    private fun base64OrNull(b: ByteArray): ByteArray? {
        val t = String(b, Charsets.ISO_8859_1).trim()
        if (t.length < 16 || !t.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' || it == '-' || it == '_' || it == '\n' || it == '\r' }) return null
        return runCatching { Base64.getMimeDecoder().decode(t.replace('-', '+').replace('_', '/')) }.getOrNull()
    }

    private fun keySeeds(boot: Boot) = listOf(
        "M|${boot.id}|${boot.token}",
        "M|${boot.token}|${boot.id}",
        "${boot.id}|${boot.token}",
        "${boot.token}|${boot.id}",
        "M|${boot.id}",
        "M|${boot.token}",
    )

    fun decodeManifest(raw: ByteArray, boot: Boot): String? {
        if (raw.isEmpty()) return null
        val layers = listOfNotNull(raw, base64OrNull(raw))
        for (layer in layers) {
            asJson(layer)?.let { return it }
            for ((n, seed) in keySeeds(boot).withIndex()) {
                val out = asJson(xor(layer, sha256(seed))) ?: continue
                if (n > 0) Log.w(TAG, "manifest decoded with fallback key #$n")
                return out
            }
        }
        return null
    }

    private fun hex(b: ByteArray, n: Int = 24) =
        b.take(n).joinToString("") { "%02x".format(it) }

    private fun printable(b: ByteArray, n: Int = 100) =
        String(b.take(n).toByteArray(), Charsets.ISO_8859_1).map { if (it in ' '..'~') it else '.' }.joinToString("")

    fun fetchKey(
        client: OkHttpClient,
        playerUrl: String,
        origin: String,
        boot: Boot,
    ): ByteArray? = runCatching {
        val request = Request.Builder()
            .url(apiUrl(origin, boot, "key"))
            .header("X-XS-P", "1")
            .header("Referer", playerUrl)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val bytes = resp.body.bytes()
            if (bytes.size != 16) {
                Log.w(TAG, "unexpected key: http=${resp.code} len=${bytes.size} hex=${hex(bytes)}")
                null
            } else {
                Log.i(TAG, "key ok")
                bytes
            }
        }
    }.onFailure { Log.w(TAG, "key failed", it) }.getOrNull()

    fun fetchManifest(
        client: OkHttpClient,
        playerUrl: String,
        origin: String,
        boot: Boot,
    ): String? = runCatching {
        val request = Request.Builder()
            .url(apiUrl(origin, boot, "manifest"))
            .header("Referer", playerUrl)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val bytes = resp.body.bytes()
            val out = decodeManifest(bytes, boot)
            if (out == null) {
                Log.w(
                    TAG,
                    "manifest undecodable: http=${resp.code} type=${resp.header("Content-Type")} " +
                        "len=${bytes.size} idLen=${boot.id.length} tokenLen=${boot.token.length} " +
                        "hex=${hex(bytes)} ascii=${printable(bytes)}",
                )
            } else {
                Log.i(TAG, "manifest ok: len=${bytes.size} json=${out.length}")
            }
            out
        }
    }.onFailure { Log.w(TAG, "manifest failed", it) }.getOrNull()

    private fun heightFromUrl(url: String): Int =
        HEIGHT_IN_PATH.find(url)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 144..4320 } ?: 0

    private fun normalizePlayable(raw: String, referer: String): String? {
        val v = raw.trim()
        if (v.isEmpty()) return null
        if (v.startsWith("#EXTM3U")) {
            return HLS_DATA_PREFIX + Base64.getEncoder().encodeToString(v.toByteArray(Charsets.UTF_8))
        }
        if (v.startsWith("data:application/vnd.apple.mpegurl", ignoreCase = true) ||
            v.startsWith("data:application/x-mpegurl", ignoreCase = true)
        ) return v
        val abs = if (v.startsWith("//")) "https:$v" else v
        val path = abs.substringBefore('?')
        if (!(path.endsWith(".m3u8", true) || path.endsWith(".mp4", true))) return null
        return when {
            abs.startsWith("http", ignoreCase = true) -> abs
            abs.startsWith("/") -> referer.trimEnd('/') + abs
            else -> null
        }
    }

    private fun describeShape(value: Any?, depth: Int = 0): String = when {
        depth > 4 -> "…"
        value is JSONObject -> value.keys().asSequence().joinToString(",", "{", "}") { k ->
            "$k:" + describeShape(value.opt(k), depth + 1)
        }
        value is JSONArray -> "[" + (if (value.length() > 0) describeShape(value.opt(0), depth + 1) else "") +
            "]x${value.length()}"
        value is String -> "str(${value.length})"
        else -> value?.javaClass?.simpleName ?: "null"
    }

    private val QUALITY_KEYS = listOf("label", "quality", "res", "resolution", "height", "name", "q")
    private val URL_KEYS = listOf("url", "u", "src", "file", "link", "uri", "href")
    private val DURATION_KEYS = listOf("duration", "dur", "d", "time", "extinf", "length")

    private val STRICT_HEIGHT = Regex("""^(?:[A-Za-z_-]{0,8}|\d{3,4}x)(\d{3,4})\s*p?$""", RegexOption.IGNORE_CASE)
    private val LABEL_HEIGHT = Regex("""(?<!\d)(\d{3,4})\s*p\b""", RegexOption.IGNORE_CASE)

    private fun heightFromText(text: String): Int {
        val t = text.trim()
        val m = STRICT_HEIGHT.find(t)?.groupValues?.get(1) ?: LABEL_HEIGHT.find(t)?.groupValues?.get(1)
        return m?.toIntOrNull()?.takeIf { it in 144..4320 } ?: 0
    }

    private fun decodeHlsDataUri(url: String): String? {
        if (!url.startsWith("data:", ignoreCase = true)) return null
        val comma = url.indexOf(',')
        if (comma < 0) return null
        return runCatching {
            String(Base64.getMimeDecoder().decode(url.substring(comma + 1)), Charsets.UTF_8)
        }.getOrNull()
    }

    internal fun heightFromPlayable(url: String): Int {
        heightFromUrl(url).let { if (it > 0) return it }
        val text = decodeHlsDataUri(url) ?: return 0
        val resolution = Regex("""RESOLUTION=\d+x(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
        if (resolution != null) return resolution
        val firstSegment = text.lineSequence().map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: return 0
        return heightFromUrl(firstSegment)
    }

    private fun looksLikeSegmentUrl(v: String): Boolean {
        val t = v.trim()
        if (!(t.startsWith("http://", true) || t.startsWith("https://", true) || t.startsWith("//"))) return false
        val path = t.substringBefore('?').lowercase()
        return !path.endsWith(".m3u8") && !path.endsWith(".mp4")
    }

    private fun segmentOf(item: Any?): Pair<String, Double>? = when (item) {
        is String -> if (looksLikeSegmentUrl(item)) item.trim() to 8.0 else null
        is JSONObject -> {
            val url = URL_KEYS.firstNotNullOfOrNull { k -> item.optString(k, "").takeIf { it.isNotBlank() } }
            val dur = DURATION_KEYS.firstNotNullOfOrNull { k ->
                item.optDouble(k, Double.NaN).takeIf { !it.isNaN() && it > 0 }
            } ?: 8.0
            if (url != null && looksLikeSegmentUrl(url)) url.trim() to dur else null
        }
        else -> null
    }

    private fun playlistFromSegments(array: JSONArray): String? {
        if (array.length() < 2) return null
        val segments = (0 until array.length()).map { segmentOf(array.opt(it)) ?: return null }
        val sb = StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n")
        sb.append("#EXT-X-TARGETDURATION:").append(kotlin.math.ceil(segments.maxOf { it.second }).toInt()).append('\n')
        sb.append("#EXT-X-MEDIA-SEQUENCE:0\n#EXT-X-PLAYLIST-TYPE:VOD\n")
        segments.forEach { (url, dur) ->
            val abs = if (url.startsWith("//")) "https:$url" else url
            sb.append("#EXTINF:").append(dur).append(",\n").append(abs).append('\n')
        }
        sb.append("#EXT-X-ENDLIST\n")
        return sb.toString()
    }

    private val QUALITY_KEY = Regex("""^\d{3,4}p?$""")
    private const val KEY_DATA_PREFIX = "data:application/octet-stream;base64,"

    private fun cleanHost(raw: String): String? =
        raw.trim().removePrefix("https://").removePrefix("http://").removePrefix("//")
            .trimEnd('/')
            .takeIf { it.isNotEmpty() && '/' !in it && ' ' !in it }

    private fun plainNumber(d: Double): String =
        BigDecimal.valueOf(d).stripTrailingZeros().toPlainString()

    fun streamsFromCdnManifest(
        json: String,
        boot: Boot,
        key: ByteArray,
        referer: String,
    ): List<PerverZijaStream> {
        val root = runCatching { JSONTokener(json).nextValue() }.getOrNull() as? JSONObject
            ?: return emptyList()
        val cdn = root.optJSONArray("cdn") ?: return emptyList()
        val hosts = (0 until cdn.length()).mapNotNull { cleanHost(cdn.optString(it, "")) }
        if (hosts.isEmpty() || key.size != 16) return emptyList()
        val keyLine = "#EXT-X-KEY:METHOD=AES-128,URI=\"" + KEY_DATA_PREFIX +
            Base64.getEncoder().encodeToString(key) + "\"\n"

        return root.keys().asSequence().filter { QUALITY_KEY.matches(it) }.toList().mapNotNull { q ->
            val entry = root.optJSONObject(q) ?: return@mapNotNull null
            val durs = entry.optJSONArray("durs") ?: return@mapNotNull null
            val count = durs.length()
            if (count == 0) return@mapNotNull null
            val lengths = DoubleArray(count) { i ->
                durs.optDouble(i, Double.NaN).takeIf { !it.isNaN() && it > 0 } ?: 10.0
            }
            val target = maxOf(ceil(lengths.maxOrNull() ?: 10.0).toInt(), entry.optInt("td", 0))
            val sb = StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n")
            sb.append("#EXT-X-TARGETDURATION:").append(target).append('\n')
            sb.append("#EXT-X-MEDIA-SEQUENCE:0\n#EXT-X-PLAYLIST-TYPE:VOD\n")
            sb.append(keyLine)
            for (i in 0 until count) {
                sb.append("#EXTINF:").append(plainNumber(lengths[i])).append(",\n")
                    .append("https://").append(hosts[i % hosts.size])
                    .append("/cdn/down/").append(boot.id).append('/')
                    .append(q).append("_enc/").append(q).append(i).append(".html\n")
            }
            sb.append("#EXT-X-ENDLIST\n")
            val height = q.trimEnd('p', 'P').toIntOrNull()?.takeIf { it in 144..4320 } ?: 0
            PerverZijaStream(
                label = if (height > 0) "${height}p" else q,
                url = HLS_DATA_PREFIX + Base64.getEncoder().encodeToString(sb.toString().toByteArray(Charsets.UTF_8)),
                referer = referer,
                height = height,
            )
        }.sortedByDescending { it.height }
    }

    fun streamsFromManifest(json: String, referer: String): List<PerverZijaStream> {
        val root = runCatching { JSONTokener(json).nextValue() }.getOrNull()
        if (root !is JSONObject && root !is JSONArray) return emptyList()
        val found = LinkedHashMap<String, Int>()
        fun add(raw: String, heightHint: Int) {
            val url = normalizePlayable(raw, referer) ?: return
            val h = if (heightHint > 0) heightHint else heightFromPlayable(url)
            val prev = found[url]
            if (prev == null || (prev == 0 && h > 0)) found[url] = h
        }
        fun visit(value: Any?, heightHint: Int) {
            when (value) {
                is JSONObject -> {
                    val sibling = QUALITY_KEYS.firstNotNullOfOrNull { k ->
                        value.opt(k)?.let { v -> if (v is String || v is Number) heightFromText(v.toString()) else 0 }
                            ?.takeIf { it > 0 }
                    } ?: 0
                    val base = if (sibling > 0) sibling else heightHint
                    value.keys().forEach { k ->
                        val h = heightFromText(k)
                        visit(value.opt(k), if (h > 0) h else base)
                    }
                }
                is JSONArray -> {
                    val synthesized = playlistFromSegments(value)
                    if (synthesized != null) add(synthesized, heightHint)
                    else for (i in 0 until value.length()) visit(value.opt(i), heightHint)
                }
                is String -> add(value, heightHint)
            }
        }
        visit(root, 0)
        if (found.isEmpty()) {
            Log.w(TAG, "manifest had no playable entries; shape=${describeShape(root)}")
        }
        return found.entries.map { (url, h) ->
            PerverZijaStream(
                label = if (h > 0) "${h}p" else "Auto",
                url = url,
                referer = referer,
                height = h,
            )
        }.sortedByDescending { it.height }
    }
}
