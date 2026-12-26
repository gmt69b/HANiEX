package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksSource
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LatestLeaksStreamResolver @Inject constructor(
    private val latestLeaksNetwork: Lazy<LatestLeaksNetwork>,
) {

    private data class Page(val html: String, val url: String)

    private data class Candidate(
        val url: String,
        val referer: String,
        val label: String,
        val height: Int,
    )

    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val HEIGHT_REGEX = Regex("""(?:^|[/_-])(\d{3,4})p(?:[/_.-]|$)""", RegexOption.IGNORE_CASE)

    private val IGNORED_HOSTS = listOf(
        "bkcdn.net", "magsrv.com", "realsrv.com", "pemsrv.com", "exoclick", "juicyads",
        "trafficjunky", "doubleclick",
    )

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase().removePrefix("www.")

    private fun originOf(url: String): String =
        runCatching {
            val u = java.net.URI(url)
            "${u.scheme}://${u.host}/"
        }.getOrDefault(url)

    private fun fetch(url: String, referer: String): Page? =
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Referer", referer)
                .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                .build()
            latestLeaksNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for $url")
                    null
                } else {
                    Page(resp.body.string(), resp.request.url.toString())
                }
            }
        }.onFailure { Log.w(TAG, "fetch failed for $url", it) }
            .getOrNull()

    private fun generic(html: String, embedUrl: String, referer: String): List<Candidate> {
        val normalized = html.replace("\\/", "/").replace("&amp;", "&")
        val urls = LinkedHashSet<String>()
        MEDIA_REGEX.findAll(normalized).forEach { urls.add(it.value) }
        org.jsoup.Jsoup.parse(normalized, embedUrl)
            .select("video source[src], video[src]")
            .forEach { el ->
                el.absUrl("src").takeIf { it.startsWith("http") }?.let(urls::add)
            }
        val usable = urls.filter { url ->
            val host = hostOf(url)
            IGNORED_HOSTS.none { host.contains(it) }
        }
        return usable.map { url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            Candidate(url, referer, if (height > 0) "${height}p" else "Server", height)
        }
    }

    private fun isStreamtapeHost(host: String): Boolean =
        listOf("streamtape.com", "streamtape.net", "streamtape.to", "streamtape.cc")
            .any { host == it || host.endsWith(".$it") }

    private fun streamtapeEmbedUrl(embedUrl: String): String {
        val uri = runCatching { java.net.URI(embedUrl) }.getOrNull() ?: return embedUrl
        val parts = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        if (parts.size < 2 || parts[0].lowercase() !in setOf("v", "e", "d")) return embedUrl
        val scheme = uri.scheme?.takeIf { it.isNotBlank() } ?: "https"
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return embedUrl
        return "$scheme://$host/e/${parts[1]}/"
    }

    private fun resolveEmbed(embedUrl: String, pageUrl: String): List<Candidate> {
        val link = if (isStreamtapeHost(hostOf(embedUrl))) {
            streamtapeEmbedUrl(embedUrl)
        } else {
            embedUrl
        }
        val page = fetch(link, pageUrl) ?: return emptyList()
        val referer = originOf(page.url)
        val extracted = LatestLeaksExtractors.streamtape(page.html, referer.trimEnd('/'))
        if (!extracted.isNullOrBlank()) {
            return listOf(Candidate(extracted, referer, "Streamtape", 0))
        }
        return generic(page.html, link, referer)
    }

    suspend fun resolve(embeds: List<String>, pageUrl: String): List<LatestLeaksSource> =
        withContext(Dispatchers.IO) {
            val candidates = embeds
                .filter { it.startsWith("http") }
                .distinct()
                .flatMap { resolveEmbed(it, pageUrl) }
                .distinctBy { it.url }
            val usedLabels = mutableSetOf<String>()
            candidates.mapIndexedNotNull { index, candidate ->
                val base = candidate.label.ifBlank { "Server ${index + 1}" }
                var label = base
                var suffix = 2
                while (!usedLabels.add(label)) {
                    label = "$base $suffix"
                    suffix++
                }
                LatestLeaksSource(
                    label = label,
                    url = candidate.url,
                    height = candidate.height,
                    referer = candidate.referer,
                )
            }.sortedByDescending { it.height }
        }

    companion object {
        private const val TAG = "LatestLeaksResolver"
    }
}
