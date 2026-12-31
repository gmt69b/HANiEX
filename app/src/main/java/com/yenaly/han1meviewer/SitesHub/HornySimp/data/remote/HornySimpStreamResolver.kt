package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpEmbed
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSource
import com.yenaly.han1meviewer.util.logHost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import dagger.Lazy

@Singleton
class HornySimpStreamResolver @Inject constructor(
    private val hornySimpNetwork: Lazy<HornySimpNetwork>,
) {

    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val FILE_REGEX = Regex("""["']?file["']?\s*:\s*["'](https?://[^"']+)["']""")
    private val HLS_KEY_REGEX = Regex("""["']?hls\d*["']?\s*:\s*["']((?:https?:)?//[^"']+|/[^"']+)["']""")
    private val SRC_REGEX = Regex("""["']?(?:src|source|url)["']?\s*[:=]\s*["'](https?://[^"']+\.(?:m3u8|mp4)[^"']*)["']""")
    private val FLUID_CONFIG_REGEX = Regex(
        """MNGFluidConfig\s*=\s*(\{.*?\})\s*;\s*(?:</script>|\n)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val PACKED_REGEX = Regex(
        """\}\('((?:[^'\\]|\\.)*)',\s*(\d+),\s*(\d+),\s*'((?:[^'\\]|\\.)*)'\.split\('\|'\)""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val WORD_REGEX = Regex("""\b\w+\b""")
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")

    private val IGNORED_HOSTS = listOf(
        "magsrv.com", "realsrv.com", "pemsrv.com", "exoclick", "juicyads", "trafficjunky",
        "doubleclick", "whitetrafsa.com", "trudigo.com", "clickadu", "bkcdn.net",
    )

    suspend fun resolve(embeds: List<HornySimpEmbed>, pageUrl: String): List<HornySimpSource> =
        coroutineScope {
            embeds.sortedBy { it.server }.take(MAX_EMBEDS).map { embed ->
                async(Dispatchers.IO) {
                    try {
                        resolveEmbed(embed, pageUrl)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "server ${embed.server} (${embed.url.logHost()}) failed", e)
                        emptyList()
                    }
                }
            }.awaitAll().flatten().distinctBy { it.label }
        }

    private fun resolveEmbed(embed: HornySimpEmbed, pageUrl: String): List<HornySimpSource> {
        val label = "Server ${embed.server}"
        val primary: HornySimpSource? = if (isFluidPlayer(embed.url)) {
            fluidPlayer(embed.url, label)
        } else {
            val host = embed.url.toHttpUrlOrNull()?.host.orEmpty().lowercase()

            val viaApi = {
                runCatching { apiStream(embed.url, pageUrl, label) }
                    .onFailure { Log.w(TAG, "api/stream failed for ${embed.url.logHost()}", it) }
                    .getOrNull()
            }
            val viaPacked = {
                runCatching { packedPlayer(embed.url, pageUrl, label) }
                    .onFailure { Log.w(TAG, "player page failed for ${embed.url.logHost()}", it) }
                    .getOrNull()
            }
            when {
                isDood(host) -> doodStream(embed.url, pageUrl, label)
                host == "streamcash.to" || host.endsWith(".streamcash.to") ->
                    streamCash(embed.url, label) ?: viaPacked()
                host.contains("vidara") -> viaApi() ?: viaPacked()
                else -> viaPacked() ?: viaApi()
            }
        }
        val stream = primary ?: return emptyList()
        return expandHls(stream, label)
    }

    private fun isDood(host: String): Boolean =
        DOOD_HOSTS.any { host == it || host.endsWith(".$it") }

    /**
     * DoodStream family: the player page names a `/pass_md5/.../<token>` path. That returns the
     * base of the file URL, which needs 10 random characters, the token and an expiry appended.
     */
    private fun doodStream(embedUrl: String, pageUrl: String, label: String): HornySimpSource? {
        val id = embedUrl.substringBefore('?').substringBefore('#').trimEnd('/').substringAfterLast('/')
        // dood.so forwards to a mirror; try the known mirror too if the forward isn't a plain redirect.
        for (candidate in listOf(embedUrl, "https://playmogo.com/e/$id")) {
            val page = runCatching { fetchPage(candidate, pageUrl) }
                .onFailure { Log.w(TAG, "dood page failed for ${candidate.logHost()}", it) }
                .getOrNull() ?: continue
            val (html, finalUrl) = page
            val passPath = PASS_MD5_REGEX.find(html)?.value ?: continue
            val origin = originOf(finalUrl) ?: continue
            val base = fetch(origin + passPath, finalUrl).trim()
            if (!base.startsWith("http")) continue
            val random = (1..10).map { RANDOM_CHARS.random() }.joinToString("")
            val token = passPath.substringAfterLast('/')
            val url = "$base$random?token=$token&expiry=${System.currentTimeMillis()}"
            return HornySimpSource(label = label, url = url, height = 0, referer = "$origin/")
        }
        return null
    }

    /** StreamCash serves a fixed HLS path per video id, on its CDN subdomain. */
    private fun streamCash(embedUrl: String, label: String): HornySimpSource? {
        val id = embedUrl.substringBefore('?').substringBefore('#').trimEnd('/').substringAfterLast('/')
        if (id.isBlank()) return null
        val referer = "https://streamcash.to/"
        val url = "https://cdn.streamcash.to/videos/$id/index.m3u8"
        val playlist = runCatching { fetch(url, referer, referer.trimEnd('/')) }
            .onFailure { Log.w(TAG, "streamcash playlist failed", it) }
            .getOrNull() ?: return null
        if (!playlist.startsWith("#EXTM3U")) return null
        return HornySimpSource(label = label, url = url, height = 0, referer = referer)
    }

    /** Body plus the URL after redirects. */
    private fun fetchPage(url: String, referer: String): Pair<String, String> {
        val request = Request.Builder().url(url).header("Referer", referer).build()
        return hornySimpNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for ${url.logHost()}")
            resp.body.string() to resp.request.url.toString()
        }
    }

    private fun isFluidPlayer(url: String): Boolean =
        url.contains("mng_fluid_player=") &&
                HornySimpConstants.HOSTNAME.any { h ->
                    val host = url.toHttpUrlOrNull()?.host.orEmpty().lowercase()
                    host == h || host.endsWith(".$h")
                }

    private fun fetch(url: String, referer: String, origin: String? = null, json: Boolean = false): String {
        val builder = Request.Builder().url(url)
            .header("Referer", referer)
            .header("Accept", if (json) "application/json,*/*;q=0.8" else "text/html,application/xhtml+xml,*/*;q=0.8")
        if (origin != null) builder.header("Origin", origin)
        return hornySimpNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for ${url.logHost()}")
            resp.body.string()
        }
    }

    private fun originOf(url: String): String? =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }

    private fun isUsable(url: String): Boolean {
        val host = url.toHttpUrlOrNull()?.host.orEmpty().lowercase()
        return host.isNotBlank() && IGNORED_HOSTS.none { host.contains(it) }
    }

    private fun fluidPlayer(playerUrl: String, label: String): HornySimpSource? {
        val base = HornySimpConstants.BASE_URL + "/"
        val html = fetch(playerUrl, base)
        val raw = FLUID_CONFIG_REGEX.find(html)?.groupValues?.get(1) ?: return null
        val config = JSONObject(raw)
        val initial = config.optJSONObject("initialStream")

        fun JSONObject.firstUrl(): String? =
            listOf("stream_url", "hls_url", "url").firstNotNullOfOrNull { key ->
                optString(key).takeIf { it.startsWith("http") }
            }

        var url = initial?.firstUrl()
        if (url == null) {

            val resolveUrl = config.optString("streamResolveUrl")
            if (resolveUrl.startsWith("http")) {
                val json = JSONObject(fetch(resolveUrl, playerUrl, json = true))
                url = json.firstUrl() ?: json.optJSONObject("stream")?.firstUrl()
            }
        }
        val finalUrl = url ?: return null
        return HornySimpSource(label = label, url = finalUrl, height = heightOf(finalUrl), referer = base)
    }

    private fun apiStream(embedUrl: String, pageUrl: String, label: String): HornySimpSource? {
        val clean = embedUrl.substringBefore('#')
        val origin = originOf(clean) ?: return null
        val fileCode = clean.substringBefore('?').trimEnd('/').substringAfterLast('/')
        if (fileCode.isBlank()) return null
        val body = JSONObject()
            .put("filecode", fileCode)
            .put("device", "android")
            .put("codecs", JSONArray())
            .toString()
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$origin/api/stream")
            .header("Origin", origin)
            .header("Referer", clean)
            .post(body)
            .build()
        val json = hornySimpNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            JSONObject(resp.body.string())
        }
        val url = json.optString("streaming_url")
        if (url.isBlank() || !isUsable(url)) return null
        return HornySimpSource(label = label, url = url, height = heightOf(url), referer = "$origin/")
    }

    private fun packedPlayer(embedUrl: String, pageUrl: String, label: String): HornySimpSource? {
        val clean = embedUrl.substringBefore('#')
        val origin = originOf(clean) ?: return null
        val html = fetch(clean, pageUrl)
        if (html.isBlank()) return null

        val texts = LinkedHashSet<String>()
        texts += html.replace("\\/", "/").replace("&amp;", "&")
        unpackAll(html).forEach { texts += it.replace("\\/", "/") }

        val candidates = LinkedHashSet<String>()
        for (text in texts) {
            HLS_KEY_REGEX.findAll(text).forEach { candidates += absolute(it.groupValues[1], origin) }
            FILE_REGEX.findAll(text).forEach { candidates += it.groupValues[1] }
            SRC_REGEX.findAll(text).forEach { candidates += it.groupValues[1] }
        }
        if (candidates.isEmpty()) {
            for (text in texts) MEDIA_REGEX.findAll(text).forEach { candidates += it.value }
        }
        val url = candidates.firstOrNull { isUsable(it) && isMediaUrl(it) } ?: return null
        return HornySimpSource(label = label, url = url, height = heightOf(url), referer = "$origin/")
    }

    private fun absolute(url: String, origin: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("/") -> origin + url
        else -> url
    }

    private fun isMediaUrl(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".m3u8") || path.endsWith(".mp4") || path.contains(".m3u8")
    }

    private fun heightOf(url: String): Int =
        HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
            ?.groupValues?.get(1)?.toIntOrNull() ?: 0

    private fun expandHls(stream: HornySimpSource, label: String): List<HornySimpSource> {
        val single = listOf(stream)
        if (!stream.url.substringBefore('?').contains(".m3u8", ignoreCase = true)) return single
        return runCatching {
            val text = fetch(stream.url, stream.referer, stream.referer.trimEnd('/'))
            if (!text.contains("#EXT-X-STREAM-INF")) return single
            val base = URI(stream.url)
            val lines = text.lines()
            val variants = mutableListOf<HornySimpSource>()
            lines.forEachIndexed { i, line ->
                if (!line.startsWith("#EXT-X-STREAM-INF")) return@forEachIndexed
                val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                    ?.trim() ?: return@forEachIndexed
                val height = RESOLUTION_REGEX.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                val kbps = (BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L) / 1000
                val tag = if (height > 0) "${height}p" else if (kbps > 0) "${kbps}k" else "auto"
                variants += HornySimpSource(
                    label = "$label · $tag",
                    url = base.resolve(uri).toString(),
                    height = height,
                    referer = stream.referer,
                )
            }
            if (variants.isEmpty()) return single
            variants.distinctBy { it.label }.sortedByDescending { it.height } +
                    stream.copy(label = "$label · Auto")
        }.onFailure { Log.w(TAG, "expandHls failed, using master", it) }.getOrDefault(single)
    }

    internal fun unpackAll(source: String): List<String> =
        PACKED_REGEX.findAll(source).mapNotNull { unpack(it) }.toList()

    private fun unpack(m: MatchResult): String? {
        val payload = m.groupValues[1].replace("\\'", "'").replace("\\\\", "\\")
        val radix = m.groupValues[2].toIntOrNull() ?: return null
        val count = m.groupValues[3].toIntOrNull() ?: return null
        val dict = m.groupValues[4].split('|')
        if (radix !in 2..62) return null

        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        fun encode(n: Int): String {
            if (n == 0) return "0"
            var value = n
            val sb = StringBuilder()
            while (value > 0) {
                sb.append(alphabet[value % radix])
                value /= radix
            }
            return sb.reverse().toString()
        }

        val lookup = HashMap<String, String>(count)
        for (i in 0 until count) {
            val key = encode(i)
            lookup[key] = dict.getOrNull(i)?.takeIf { it.isNotEmpty() } ?: key
        }
        return WORD_REGEX.replace(payload) { lookup[it.value] ?: it.value }
    }

    companion object {
        private const val TAG = "HornySimpResolver"
        private const val MAX_EMBEDS = 3
        private val DOOD_HOSTS = listOf("dood.so", "playmogo.com")
        private val PASS_MD5_REGEX = Regex("""/pass_md5/[\w\-]+/[\w\-]+""")
        private const val RANDOM_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    }
}
