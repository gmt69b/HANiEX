package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDEmbed
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDSource
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XXXParodyHDStreamResolver @Inject constructor(
    private val xxxParodyHdNetwork: Lazy<XXXParodyHDNetwork>,
) {

    private data class Page(val html: String, val url: String)

    private val client: OkHttpClient get() = xxxParodyHdNetwork.get().sharedOkHttpClient

    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val DOOD_TOKEN_REGEX = Regex("""[?&]token=([A-Za-z0-9]+)""")

    private val IGNORED_HOSTS = listOf(
        "magsrv.com", "pemsrv.com", "exoclick", "juicyads", "trafficjunky",
        "doubleclick", "googlesyndication", "wpadmngr", "exoclick", "cloudflareinsights",
    )

    private val HOST_PRIORITY = listOf(
        "seen", "voe", "mixdrop", "doodstream", "flyfile", "doodstream-2",
        "peestream", "lulustream", "frame",
    )

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase().removePrefix("www.")

    private fun originOf(url: String): String =
        runCatching {
            val u = java.net.URI(url)
            "${u.scheme}://${u.host}"
        }.getOrDefault(url)

    private fun fetchPage(url: String, referer: String, extra: Map<String, String> = emptyMap()): Page? =
        runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("Referer", referer)
                .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
            extra.forEach { (k, v) -> builder.header(k, v) }
            PeePlayerSession.cookieHeader(hostOf(url))?.let { builder.header("Cookie", it) }
            client.newCall(builder.build()).execute().use { resp ->
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${url.substringBefore('?')}")
                    null
                } else {
                    Page(body, resp.request.url.toString())
                }
            }
        }.onFailure { Log.w(TAG, "fetch failed for ${url.substringBefore('?')}", it) }
            .getOrNull()

    private fun fetchText(url: String, referer: String, extra: Map<String, String> = emptyMap()): String? =
        runCatching {
            val builder = Request.Builder().url(url).header("Referer", referer)
            extra.forEach { (k, v) -> builder.header(k, v) }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body.string()
            }
        }.onFailure { Log.w(TAG, "fetchText failed", it) }.getOrNull()

    private fun source(label: String, url: String, referer: String, height: Int = 0) =
        XXXParodyHDSource(label = label, url = url, height = height, referer = referer)

    private fun resolveOne(embed: XXXParodyHDEmbed, pageUrl: String): List<XXXParodyHDSource> {
        val url = embed.url
        val host = hostOf(url)
        val origin = originOf(url)
        val label = embed.label.ifBlank { host }
        val key = embed.key.lowercase()

        if (host == "peeplayer.com" || host.endsWith(".peeplayer.com") || key == "peestream") {
            return XXXParodyHDPeePlayer { client }.resolve(url, pageUrl).sources
        }
        if (host == "flyfile.app" || host.endsWith(".flyfile.app") || key == "flyfile") {
            return resolveFlyFile(url, label)
        }
        if (host == "frame.st" || host == "framestream.cv" || key == "frame") {
            // Frame serves AES-encrypted fMP4 chunks wrapped in PNGs; needs a local decrypt proxy.
            return emptyList()
        }

        val page = fetchPage(url, pageUrl) ?: return emptyList()
        val html = page.html
        val pageOrigin = originOf(page.url)

        return when {
            host == "seen.st" || host.endsWith(".seen.st") || key == "seen" -> {
                XXXParodyHDExtractors.seen(html)?.let { listOf(source(label, it, "$pageOrigin/")) }
                    ?: emptyList()
            }

            host == "voe.sx" || key == "voe" || html.contains("Redirecting...", ignoreCase = true) -> {
                val target = XXXParodyHDExtractors.voeRedirect(html)
                val finalHtml = if (target != null) fetchPage(target, url)?.html.orEmpty() else html
                val finalReferer = if (target != null) originOf(target) else pageOrigin
                XXXParodyHDExtractors.voeStreams(finalHtml).mapIndexed { i, stream ->
                    source(if (i == 0) label else "$label (${i + 1})", stream, "$finalReferer/")
                }
            }

            host == "mixdrop.ag" || host == "mixdrop.co" || host == "mixdroop.net" || key == "mixdrop" -> {
                XXXParodyHDExtractors.mixdrop(html)?.let { listOf(source(label, it, "$pageOrigin/")) }
                    ?: emptyList()
            }

            host == "lulustream.com" || host == "luplaylu.com" || key == "lulustream" -> {
                XXXParodyHDExtractors.lulu(html)?.let { listOf(source(label, it, "$pageOrigin/")) }
                    ?: emptyList()
            }

            host == "vinovo.to" || host.endsWith(".vinovo.to") || key == "doodstream-2" -> {
                resolveVinovo(html, url, label) ?: emptyList()
            }

            html.contains("/pass_md5/") -> resolveDood(html, url, label)

            else -> generic(html, page.url, label, IGNORED_HOSTS)
        }
    }

    private fun resolveFlyFile(embedUrl: String, label: String): List<XXXParodyHDSource> {
        val code = XXXParodyHDExtractors.flyfileCode(embedUrl) ?: return emptyList()
        val origin = originOf(embedUrl)
        val json = fetchText(
            "https://api.flyfile.app/api/streaming/assign/$code",
            "$origin/",
            mapOf(
                "x-flyfile-host" to hostOf(embedUrl),
                "Origin" to origin,
                "Accept" to "application/json",
            ),
        ) ?: return emptyList()
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val server = obj.optString("url").trim()
        val token = obj.optString("token").trim()
        if (!server.startsWith("http") || token.isBlank()) return emptyList()
        return listOf(source(label, "$server/hls/$token/master.m3u8", "$origin/"))
    }

    private fun resolveVinovo(html: String, embedUrl: String, label: String): List<XXXParodyHDSource> {
        val meta = XXXParodyHDExtractors.vinovoMeta(html) ?: return emptyList()
        val origin = originOf(embedUrl)
        val body = FormBody.Builder()
            .add("recaptcha", "")
            .add("token", meta.token)
            .build()
        val json = runCatching {
            client.newCall(
                Request.Builder()
                    .url("$origin/api/file/url/${meta.fileCode}")
                    .post(body)
                    .header("Referer", embedUrl)
                    .header("Origin", origin)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Accept", "*/*")
                    .build(),
            ).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body.string()
            }
        }.onFailure { Log.w(TAG, "vinovo api failed", it) }.getOrNull() ?: return emptyList()
        val token = runCatching { JSONObject(json) }.getOrNull()?.optString("token").orEmpty()
        if (token.isBlank()) return emptyList()
        return listOf(source(label, "${meta.base.trimEnd('/')}/stream/$token", "$origin/"))
    }

    private fun resolveDood(html: String, embedUrl: String, label: String): List<XXXParodyHDSource> {
        val origin = originOf(embedUrl)
        val pass = XXXParodyHDExtractors.doodPass(html) ?: return emptyList()
        val token = DOOD_TOKEN_REGEX.find(html)?.groupValues?.get(1)
            ?: pass.substringAfterLast('/')
        val prefix = fetchText(
            origin + pass,
            embedUrl,
            mapOf("X-Requested-With" to "XMLHttpRequest", "Accept" to "*/*"),
        )?.trim().orEmpty()
        if (!prefix.startsWith("http")) return emptyList()
        val random = (1..10).map { DOOD_ALPHABET.random() }.joinToString("")
        val stream = "$prefix$random?token=$token&expiry=${System.currentTimeMillis()}"
        return listOf(source(label, stream, "$origin/"))
    }

    private fun generic(html: String, pageUrl: String, label: String, ignored: List<String>): List<XXXParodyHDSource> {
        val texts = listOf(html) + XXXParodyHDExtractors.unpackAll(html)
        val urls = LinkedHashSet<String>()
        texts.forEach { text ->
            MEDIA_REGEX.findAll(text.replace("\\/", "/").replace("&amp;", "&"))
                .forEach { urls.add(it.value) }
        }
        org.jsoup.Jsoup.parse(html, pageUrl)
            .select("video source[src], video[src]")
            .forEach { el -> el.absUrl("src").takeIf { it.startsWith("http") }?.let(urls::add) }
        return urls.filter { url ->
            val host = hostOf(url)
            ignored.none { host.contains(it) }
        }.map { source(label, it, "${originOf(pageUrl)}/") }
    }

    suspend fun resolve(embeds: List<XXXParodyHDEmbed>, pageUrl: String): List<XXXParodyHDSource> =
        withContext(Dispatchers.IO) {
            val ordered = embeds
                .filter { it.url.startsWith("http") }
                .distinctBy { it.url }
                .sortedBy { e ->
                    val p = HOST_PRIORITY.indexOf(e.key.lowercase())
                    if (p >= 0) p else HOST_PRIORITY.size
                }
            val sources = mutableListOf<XXXParodyHDSource>()
            for (embed in ordered) {
                runCatching { resolveOne(embed, pageUrl) }
                    .onFailure { Log.w(TAG, "resolve failed for ${embed.label}", it) }
                    .getOrDefault(emptyList())
                    .let(sources::addAll)
                if (sources.size >= MAX_SOURCES) break
            }
            sources.distinctBy { it.url }.sortedByDescending { it.height }
        }

    companion object {
        private const val TAG = "XXXParodyHDResolver"
        private const val MAX_SOURCES = 6
        private const val DOOD_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    }
}
