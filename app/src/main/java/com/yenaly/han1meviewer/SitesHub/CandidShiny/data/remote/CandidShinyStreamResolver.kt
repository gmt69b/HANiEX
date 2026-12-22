package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.util.logHost

import android.util.Base64
import android.util.Log
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinySource
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import dagger.Lazy
import java.io.IOException

class CandidShinyHostException(
    val host: String,
    val httpCode: Int,
    val detail: String = "",
) : IOException("$host HTTP $httpCode $detail".trim())

class CandidShinyUnsupportedHostException(
    val host: String,
    val detail: String = "",
) : IOException("$host: $detail".trim())

data class CandidShinyResolveResult(
    val sources: List<CandidShinySource>,
    val error: String,
    val title: String = "",
)

private class ResolvedEmbed(
    val sources: List<CandidShinySource>,
    val title: String = "",
)

@Singleton
class CandidShinyStreamResolver @Inject constructor(
    private val candidShinyNetwork: Lazy<CandidShinyNetwork>,
) {

    private val peePlayer by lazy {
        CandidShinyPeePlayer { candidShinyNetwork.get().sharedOkHttpClient }
    }

    private val bysePlayer by lazy {
        CandidShinyByse { candidShinyNetwork.get().sharedOkHttpClient }
    }

    private val PCR_REGEX = Regex("""window\.__PCr\s*=\s*['"]([A-Za-z0-9+/=_\-\s]+)['"]""")
    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:m3u8|mp4|mkv|webm|m4v|mov)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val CONFIG_URL_REGEX = Regex(
        """["']?(?:file|src|source|url|stream|hls|video_url|videoUrl|contentUrl)["']?\s*[:=]\s*["'](https?:(?://|\\?/\\?/)[^"'\s<>]+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val ATOB_REGEX = Regex("""atob\(\s*["']([A-Za-z0-9+/=_\-]{16,})["']\s*\)""")
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)
    private val PACKED_REGEX = Regex(
        """\}\('((?:[^'\\]|\\.)*)',\s*(\d+),\s*(\d+),\s*'((?:[^'\\]|\\.)*)'\.split\('\|'\)""",
    )
    private val DOOD_PASS_REGEX = Regex("""/pass_md5/[A-Za-z0-9_\-/]+""")
    private val DOOD_TOKEN_REGEX = Regex("""[?&]token=([A-Za-z0-9]+)""")

    fun resolve(embeds: List<String>, pageUrl: String): CandidShinyResolveResult {
        val errors = LinkedHashMap<String, String>()
        for (embed in embeds.take(MAX_EMBEDS)) {
            val host = CandidShinyConstants.hostOf(embed).ifBlank { embed.logHost() }
            try {
                val resolved = resolveOne(embed, pageUrl)
                if (resolved.sources.isNotEmpty()) {
                    return CandidShinyResolveResult(resolved.sources, "", resolved.title)
                }
                errors.putIfAbsent(host, text(R.string.candidshiny_err_host_unsupported, host))
            } catch (e: CandidShinyHostException) {
                Log.w(TAG, "host failed ${e.host}: HTTP ${e.httpCode} ${e.detail}")
                errors[host] = describe(e)
            } catch (e: CandidShinyUnsupportedHostException) {
                Log.w(TAG, "host unsupported ${e.host}: ${e.detail}")
                errors[host] = if (e.detail.isBlank()) {
                    text(R.string.candidshiny_err_host_unsupported, host)
                } else {
                    text(R.string.candidshiny_err_host_message, host, e.detail)
                }
            } catch (e: Exception) {
                Log.w(TAG, "resolve failed for ${embed.logHost()}", e)
                errors[host] = text(
                    R.string.candidshiny_err_host_network,
                    host,
                    e.message ?: e.javaClass.simpleName,
                )
            }
        }
        val message = errors.values.joinToString("\n")
            .ifBlank { text(R.string.candidshiny_err_no_link) }
        return CandidShinyResolveResult(emptyList(), message)
    }

    private fun text(id: Int, vararg args: Any): String = applicationContext.getString(id, *args)

    fun describe(e: CandidShinyHostException): String = when {
        e.httpCode in 500..599 -> text(R.string.candidshiny_err_host_down, e.host, e.httpCode)
        e.httpCode == 401 || e.httpCode == 403 || e.httpCode == 429 ->
            text(R.string.candidshiny_err_host_blocked, e.host, e.httpCode)
        e.httpCode > 0 -> text(R.string.candidshiny_err_host_http, e.host, e.httpCode)
        else -> text(R.string.candidshiny_err_host_network, e.host, e.detail.ifBlank { "?" })
    }

    private fun isIgnored(url: String): Boolean = CandidShinyConstants.isIgnoredMediaHost(url)

    private fun resolveOne(embedUrl: String, pageUrl: String): ResolvedEmbed =
        if (CandidShinyConstants.streamIdOf(embedUrl) != null) {
            ResolvedEmbed(resolveStreamcash(embedUrl, pageUrl))
        } else {
            resolveExternal(CandidShinyConstants.toEmbedPath(embedUrl), pageUrl)
        }

    private fun decodeConfig(html: String): JSONObject? {
        val raw = PCR_REGEX.find(html)?.groupValues?.get(1)?.replace(Regex("\\s"), "") ?: return null
        val bytes = runCatching { Base64.decode(raw, Base64.DEFAULT) }
            .recoverCatching { Base64.decode(raw, Base64.URL_SAFE) }
            .getOrNull() ?: return null
        return runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
    }

    private fun resolveStreamcash(embedUrl: String, pageUrl: String): List<CandidShinySource> {
        val request = Request.Builder()
            .url(embedUrl)
            .header("Referer", pageUrl)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()
        val html = runCatching {
            candidShinyNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${embedUrl.logHost()}")
                    ""
                } else {
                    resp.body.string()
                }
            }
        }.onFailure { Log.w(TAG, "embed fetch failed for ${embedUrl.logHost()}", it) }
            .getOrDefault("")

        val urls = LinkedHashSet<String>()
        decodeConfig(html)?.optString("src").orEmpty()
            .replace("\\/", "/")
            .takeIf { it.startsWith("http") }
            ?.let(urls::add)

        if (urls.isEmpty()) {
            MEDIA_REGEX.findAll(html.replace("\\/", "/").replace("&amp;", "&"))
                .forEach { urls.add(it.value) }
        }

        val usable = urls.filter { !isIgnored(it) }.ifEmpty {
            listOfNotNull(CandidShinyConstants.streamIdOf(embedUrl)?.let(CandidShinyConstants::hlsUrl))
        }
        return toSources(usable, CandidShinyConstants.STREAM_REFERER)
    }

    private fun toSources(urls: List<String>, referer: String): List<CandidShinySource> =
        urls.mapIndexed { index, url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = when {
                height > 0 -> "${height}p"
                urls.size == 1 -> "Default"
                else -> "Source ${index + 1}"
            }
            CandidShinySource(label = label, url = url, height = height, referer = referer)
        }.distinctBy { it.label }.sortedByDescending { it.height }

    private fun originOf(url: String): String {
        val u = runCatching { java.net.URI(url) }.getOrNull() ?: return ""
        val host = u.host ?: return ""
        return "${u.scheme ?: "https"}://$host/"
    }

    private fun fetchText(url: String, headers: Map<String, String> = emptyMap()): String =
        fetchTextWithUrl(url, headers).first

    /** Returns the body and the URL it was finally served from (after redirects/mirror hops). */
    private fun fetchTextWithUrl(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): Pair<String, String> {
        val host = CandidShinyConstants.hostOf(url)
        val builder = Request.Builder().url(url)
            .header("Accept", "text/html,application/xhtml+xml,application/json,*/*;q=0.8")
        headers.forEach { (k, v) -> builder.header(k, v) }
        return try {
            candidShinyNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { resp ->
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) {
                    val apiError = runCatching { JSONObject(body).optString("error") }
                        .getOrDefault("")
                    throw CandidShinyHostException(host, resp.code, apiError)
                }
                body to resp.request.url.toString()
            }
        } catch (e: CandidShinyHostException) {
            throw e
        } catch (e: IOException) {
            throw CandidShinyHostException(host, 0, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun resolvePee(embedUrl: String, pageUrl: String, html: String? = null): ResolvedEmbed {
        val result = peePlayer.resolve(embedUrl, pageUrl, html)
        return ResolvedEmbed(result.sources, result.title.trim())
    }

    private fun resolveExternal(inputUrl: String, pageUrl: String, depth: Int = 0): ResolvedEmbed {
        // PeePlayer first serves a "just a moment" placeholder, so it fetches its own page.
        if (CandidShinyConstants.isAnyPathPlayerHost(CandidShinyConstants.hostOf(inputUrl))) {
            return resolvePee(inputUrl, pageUrl)
        }
        val (html, landedUrl) = fetchTextWithUrl(
            inputUrl,
            mapOf("Referer" to pageUrl, "Accept-Language" to "en-US,en;q=0.9"),
        )
        // Mirror domains redirect to each other, so everything after this point must use the
        // host that actually served the page.
        val embedUrl = landedUrl
        val host = CandidShinyConstants.hostOf(embedUrl)
        val referer = originOf(embedUrl)

        if (html.contains("PeeStream") || html.contains("window.__PPK")) {
            return resolvePee(embedUrl, pageUrl, html)
        }

        if (html.contains("Byse Frontend", ignoreCase = true) ||
            html.contains("video-embed-mode")
        ) {
            return resolveByse(embedUrl, pageUrl)
        }

        if (html.contains("/pass_md5/")) {
            return resolveDood(embedUrl, host, html, pageUrl)
        }
        if (CandidShinyConstants.isDoodHost(host)) {
            val gone = html.contains("Video not found", ignoreCase = true) ||
                html.contains("File not found", ignoreCase = true) ||
                html.contains("deleted", ignoreCase = true)
            throw CandidShinyUnsupportedHostException(
                host,
                if (gone) "video was removed" else "no stream found on the player page",
            )
        }

        val texts = ArrayList<String>()
        texts += html
        texts.addAll(unpackAll(html))
        ATOB_REGEX.findAll(html).forEach { m ->
            runCatching { String(Base64.decode(m.groupValues[1], Base64.DEFAULT), Charsets.UTF_8) }
                .getOrNull()?.takeIf { it.contains("http") }?.let(texts::add)
        }

        val urls = LinkedHashSet<String>()
        texts.forEach { raw ->
            val clean = raw.replace("\\/", "/").replace("&amp;", "&")
            MEDIA_REGEX.findAll(clean).forEach { m ->
                if (!isIgnored(m.value)) urls.add(m.value)
            }
            // Players that put an extension-less stream URL in their config (file:"...", src:"...").
            if (urls.isEmpty()) {
                CONFIG_URL_REGEX.findAll(clean).forEach { m ->
                    val u = m.groupValues[1].replace("\\/", "/")
                    if (u.startsWith("http") && !isIgnored(u) &&
                        !Regex("\\.(?:jpe?g|png|webp|gif|vtt|srt|css|js)(?:\\?|$)", RegexOption.IGNORE_CASE)
                            .containsMatchIn(u.substringBefore('#'))
                    ) urls.add(u)
                }
            }
        }
        if (urls.isNotEmpty()) return ResolvedEmbed(toSources(urls.toList(), referer))

        // Wrapper player: the real stream lives in a nested iframe on another host.
        if (depth < MAX_EMBED_DEPTH) {
            val nested = LinkedHashSet<String>()
            val _ = runCatching {
                Jsoup.parse(html, embedUrl).select("iframe[src]").forEach { f ->
                    val src = f.absUrl("src")
                    if (src.startsWith("http") && !isIgnored(src) &&
                        CandidShinyConstants.hostOf(src) != host &&
                        !CandidShinyConstants.isSiteUrl(src)
                    ) nested += src
                }
            }
            CandidShinyConstants.findExternalEmbedUrls(html).forEach { u ->
                if (CandidShinyConstants.hostOf(u) != host) nested += u
            }
            for (inner in nested.take(2)) {
                val found = runCatching {
                    if (CandidShinyConstants.streamIdOf(inner) != null) {
                        ResolvedEmbed(resolveStreamcash(inner, embedUrl))
                    } else {
                        resolveExternal(CandidShinyConstants.toEmbedPath(inner), embedUrl, depth + 1)
                    }
                }.onFailure { Log.w(TAG, "nested embed failed for ${inner.logHost()}", it) }
                    .getOrNull()
                if (found != null && found.sources.isNotEmpty()) return found
            }
        }
        return ResolvedEmbed(emptyList())
    }

    private fun resolveByse(embedUrl: String, pageUrl: String): ResolvedEmbed {
        val result = bysePlayer.resolve(embedUrl, pageUrl)
        return ResolvedEmbed(result.sources, result.title.trim())
    }

    private fun doodTitle(html: String): String {
        val raw = runCatching { Jsoup.parse(html).title() }.getOrDefault("").trim()
        return raw.replace(DOOD_TITLE_SUFFIX, "").trim()
    }

    private fun resolveDood(
        embedUrl: String,
        host: String,
        html: String,
        pageUrl: String,
    ): ResolvedEmbed {
        val origin = originOf(embedUrl)
        var page = html
        var lastDetail = "no stream link"
        repeat(DOOD_ATTEMPTS) { attempt ->
            val pass = DOOD_PASS_REGEX.find(page)?.value
            if (pass == null) {
                lastDetail = "stream handshake missing"
            } else {
                val token = DOOD_TOKEN_REGEX.find(page)?.groupValues?.get(1)
                    ?: pass.substringAfterLast('/')
                val prefix = fetchText(
                    origin.trimEnd('/') + pass,
                    mapOf(
                        "Referer" to embedUrl,
                        "Accept" to "*/*",
                        "X-Requested-With" to "XMLHttpRequest",
                    ),
                ).trim()
                if (prefix.startsWith("http")) {
                    val random = (1..10).map { DOOD_ALPHABET.random() }.joinToString("")
                    val url = "$prefix$random?token=$token&expiry=${System.currentTimeMillis()}"
                    Log.i(TAG, "dood style source on $host")
                    return ResolvedEmbed(
                        sources = listOf(
                            CandidShinySource(label = "Default", url = url, height = 0, referer = origin),
                        ),
                        title = doodTitle(html),
                    )
                }
                lastDetail = if (prefix.equals("RELOAD", ignoreCase = true)) {
                    "player asked to reload"
                } else {
                    "unexpected stream response"
                }
            }
            if (attempt < DOOD_ATTEMPTS - 1) {
                // The player page hands out a fresh token on every load; try once more.
                page = fetchText(
                    embedUrl,
                    mapOf("Referer" to pageUrl, "Accept-Language" to "en-US,en;q=0.9"),
                )
            }
        }
        throw CandidShinyUnsupportedHostException(host, lastDetail)
    }

    private fun unpackAll(html: String): List<String> =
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

    companion object {
        private const val TAG = "CandidShinyResolver"
        private const val MAX_EMBEDS = 3
        private const val MAX_EMBED_DEPTH = 2
        private const val DOOD_ATTEMPTS = 2
        private const val DOOD_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        private val DOOD_TITLE_SUFFIX =
            Regex("""\s*[-–|]\s*(?:dood\w*|playmogo)\s*$""", RegexOption.IGNORE_CASE)
    }
}
