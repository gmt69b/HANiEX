package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSource
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PornHoarderStreamResolver @Inject constructor(
    private val pornHoarderNetwork: Lazy<PornHoarderNetwork>,
) {

    private data class Page(val html: String, val url: String)

    private val client: OkHttpClient get() = pornHoarderNetwork.get().sharedOkHttpClient

    private val IGNORED_HOSTS = listOf(
        "magsrv.com", "pemsrv.com", "exoclick", "juicyads", "trafficjunky",
        "doubleclick", "googlesyndication", "wpadmngr", "cloudflareinsights",
        "google-analytics", "googletagmanager",
    )

    private val HOST_PRIORITY = listOf(
        "lulustream", "doodstream", "streamtape", "voe", "mixdrop",
        "filemoon", "streamwish", "vidhide", "vidguard", "vidnest",
        "bigwarp", "netu", "veev",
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
            client.newCall(builder.build()).execute().use { resp ->
                val body = runCatching { resp.body.string() }.getOrDefault("")
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${url.substringBefore('?')}")
                    null
                } else {
                    Page(body, resp.request.url.toString())
                }
            }
        }.onFailure { Log.w(TAG, "fetch failed for ${url.substringBefore('?')}", it) }.getOrNull()

    private fun fetchText(url: String, referer: String, extra: Map<String, String> = emptyMap()): String? =
        runCatching {
            val builder = Request.Builder().url(url).header("Referer", referer)
            extra.forEach { (k, v) -> builder.header(k, v) }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body.string()
            }
        }.onFailure { Log.w(TAG, "fetchText failed", it) }.getOrNull()

    private fun source(label: String, url: String, referer: String, height: Int = 0) =
        PornHoarderSource(label = label, url = url, height = height, referer = referer)

    /**
     * The gateway player only reveals the chosen host (e.g. lplaygo.com/e/<id>) after posting
     * the play form. The token comes from the detail page's player iframe / embedUrl.
     */
    private fun gatewayEmbed(token: String, pageUrl: String): String? {
        if (token.isBlank()) return null
        val url = PornHoarderConstants.gatewayPlayerUrl(token)
        val body = FormBody.Builder().add("play", "").build()
        val referers = listOf(
            "${PornHoarderConstants.BASE_URL}/",
            pageUrl.takeIf { it.isNotBlank() } ?: "${PornHoarderConstants.BASE_URL}/",
        ).distinct()
        for (referer in referers) {
            val html = runCatching {
                client.newCall(
                    Request.Builder()
                        .url(url)
                        .post(body)
                        .header("Referer", referer)
                        .header("Origin", PornHoarderConstants.BASE_URL)
                        .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .build(),
                ).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body.string()
                }
            }.onFailure { Log.w(TAG, "gateway POST failed", it) }.getOrNull()
            val embed = html?.let(PornHoarderExtractors::gatewayEmbedUrl)
            if (!embed.isNullOrBlank()) return embed
        }
        return null
    }

    private fun resolveOne(embedUrl: String, pageUrl: String, gatewayReferer: String): List<PornHoarderSource> {
        val host = hostOf(embedUrl)
        val origin = originOf(embedUrl)
        val label = PornHoarderExtractors.hostLabel(host)
        val key = label.lowercase()

        val embed = fetchPage(embedUrl, gatewayReferer)
        val page = embed ?: return emptyList()
        val html = page.html
        val pageOrigin = originOf(page.url)
        val finalHost = hostOf(page.url)
        val finalLabel = if (finalHost.isNotBlank() && finalHost != host) {
            PornHoarderExtractors.hostLabel(finalHost)
        } else {
            label
        }

        if (finalHost == "streamtape.com" || finalHost == "streamtape.to" || key == "streamtape") {
            PornHoarderExtractors.streamtape(html, pageOrigin)?.let {
                return listOf(source(finalLabel, it, "$pageOrigin/"))
            }
        }

        if (finalHost == "voe.sx" || key == "voe" || html.contains("Redirecting...", ignoreCase = true)) {
            val target = PornHoarderExtractors.voeRedirect(html)
            val finalHtml = if (target != null) fetchPage(target, embedUrl)?.html.orEmpty() else html
            val finalReferer = if (target != null) originOf(target) else pageOrigin
            val streams = PornHoarderExtractors.voeStreams(finalHtml)
            if (streams.isNotEmpty()) {
                return streams.mapIndexed { i, stream ->
                    source(if (i == 0) finalLabel else "$finalLabel (${i + 1})", stream, "$finalReferer/")
                }
            }
        }

        if (key == "mixdrop" || finalHost.contains("mixdrop")) {
            PornHoarderExtractors.mixdrop(html)?.let {
                return listOf(source(finalLabel, it, "$pageOrigin/"))
            }
        }

        if (key == "lulustream" || finalHost.contains("lulu") || finalHost.contains("lplaygo") ||
            finalHost.contains("luplaylu")
        ) {
            // LuluStream binds the signed CDN URL to the User-Agent that fetched the embed
            // page. Both this request and the player's OkHttpDataSource inherit the shared
            // client's app User-Agent, so keep them on the same client/interceptor chain.
            PornHoarderExtractors.lulu(html)?.let {
                return listOf(source(finalLabel, it, "$pageOrigin/"))
            }
        }

        if (html.contains("/pass_md5/")) {
            resolveDood(html, page.url, finalLabel)?.let { return it }
        }

        if (key == "doodstream" || finalHost.contains("playmogo") || finalHost.contains("dood")) {
            resolveDood(html, page.url, finalLabel)?.let { return it }
        }

        val generic = generic(html, page.url, finalLabel)
        if (generic.isNotEmpty()) return generic

        // Some hosts (e.g. streamwish/filemoon) keep the real player on a nested path.
        val nested = html.takeIf { it.contains("iframe", ignoreCase = true) }?.let {
            org.jsoup.Jsoup.parse(it, page.url)
                .select("iframe[src]")
                .mapNotNull { el ->
                    val src = el.absUrl("src").ifBlank { el.attr("src") }
                    src.takeIf { s ->
                        s.startsWith("http") && !s.contains("google") && !s.contains("ads") &&
                            hostOf(s) != finalHost
                    }
                }
                .firstOrNull()
        }
        if (nested != null) {
            val nestedPage = fetchPage(nested, page.url) ?: return emptyList()
            val nestedLabel = PornHoarderExtractors.hostLabel(hostOf(nested))
            val nestedGeneric = generic(nestedPage.html, nestedPage.url, nestedLabel)
            if (nestedGeneric.isNotEmpty()) return nestedGeneric
        }

        return emptyList()
    }

    private fun resolveDood(html: String, embedUrl: String, label: String): List<PornHoarderSource>? {
        val origin = originOf(embedUrl)
        val pass = PornHoarderExtractors.doodPass(html) ?: return null
        val token = PornHoarderExtractors.doodToken(html) ?: pass.substringAfterLast('/')
        val prefix = fetchText(
            origin + pass,
            embedUrl,
            mapOf("X-Requested-With" to "XMLHttpRequest", "Accept" to "*/*"),
        )?.trim().orEmpty()
        if (!prefix.startsWith("http")) return null
        val random = (1..10).map { DOOD_ALPHABET.random() }.joinToString("")
        val stream = "$prefix$random?token=$token&expiry=${System.currentTimeMillis()}"
        return listOf(source(label, stream, "$origin/"))
    }

    private fun generic(html: String, pageUrl: String, label: String): List<PornHoarderSource> {
        val urls = PornHoarderExtractors.mediaUrls(html, IGNORED_HOSTS, pageUrl)
        return urls.map { source(label, it, "${originOf(pageUrl)}/") }
    }

    suspend fun resolve(token: String, pageUrl: String): List<PornHoarderSource> =
        withContext(Dispatchers.IO) {
            val embedUrl = gatewayEmbed(token, pageUrl) ?: return@withContext emptyList()
            val gatewayReferer = PornHoarderConstants.gatewayPlayerUrl(token)
            runCatching { resolveOne(embedUrl, pageUrl, gatewayReferer) }
                .onFailure { Log.w(TAG, "resolve failed for $embedUrl", it) }
                .getOrDefault(emptyList())
                .distinctBy { it.url }
                .sortedByDescending { it.height }
                .take(MAX_SOURCES)
        }

    companion object {
        private const val TAG = "PornHoarderResolver"
        private const val MAX_SOURCES = 6
        private const val DOOD_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    }
}
