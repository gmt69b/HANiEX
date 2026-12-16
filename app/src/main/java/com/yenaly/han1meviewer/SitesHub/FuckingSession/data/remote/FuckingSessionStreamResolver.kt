package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionHosts
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionServer
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionSource
import okhttp3.Request
import org.jsoup.Jsoup
import dagger.Lazy

@Singleton
class FuckingSessionStreamResolver @Inject constructor(
    private val fuckingSessionNetwork: Lazy<FuckingSessionNetwork>,
) {

    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp4|m3u8)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)

    private val IGNORED_HOSTS = listOf(
        "bkcdn.net", "magsrv.com", "realsrv.com", "pemsrv.com", "exoclick", "juicyads",
        "trafficjunky", "doubleclick",
    )

    /** Returns an empty list when this server cannot be played. */
    fun resolve(server: FuckingSessionServer, pageUrl: String): List<FuckingSessionSource> =
        runCatching {
            when (FuckingSessionHosts.hostOf(server.url)) {
                FuckingSessionHosts.STREAMTAPE -> streamtape(server.url, pageUrl)
                FuckingSessionHosts.MIXDROP -> mixdrop(server.url, pageUrl)
                FuckingSessionHosts.PLAYMOGO -> dood(server.url, pageUrl)
                else -> resolveOne(server.url, pageUrl)
            }
        }
            .onFailure { Log.w(TAG, "resolve failed for ${server.url.logHost()}", it) }
            .getOrDefault(emptyList())

    private data class Page(val html: String, val url: String)

    private fun fetch(url: String, referer: String): Page? {
        val request = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()
        return fuckingSessionNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "HTTP ${resp.code} for ${url.logHost()}")
                null
            } else {
                Page(resp.body.string(), resp.request.url.toString())
            }
        }
    }

    private fun single(url: String, referer: String) =
        listOf(FuckingSessionSource(label = "Default", url = url, height = 0, referer = referer))

    private fun streamtape(link: String, pageUrl: String): List<FuckingSessionSource> {
        val page = fetch(link.replace("/v/", "/e/"), pageUrl) ?: return emptyList()
        val referer = originOf(page.url)
        val url = FuckingSessionExtractors.streamtape(page.html, referer.trimEnd('/')) ?: return emptyList()
        return single(url, referer)
    }

    private fun mixdrop(link: String, pageUrl: String): List<FuckingSessionSource> {
        val page = fetch(link.replace("/f/", "/e/"), pageUrl) ?: return emptyList()
        val url = FuckingSessionExtractors.mixdrop(page.html) ?: return emptyList()
        return single(url, originOf(page.url))
    }

    private fun dood(link: String, pageUrl: String): List<FuckingSessionSource> {
        val page = fetch(link.replace("/d/", "/e/"), pageUrl) ?: return emptyList()
        val pass = FuckingSessionExtractors.doodPassPath(page.html) ?: return emptyList()
        val referer = originOf(page.url)
        val base = fetch(referer.trimEnd('/') + pass, page.url)?.html?.trim().orEmpty()
        if (!base.startsWith("http")) return emptyList()
        val alphabet = ('A'..'Z') + ('a'..'z') + ('0'..'9')
        val random = (1..10).map { alphabet.random() }.joinToString("")
        val token = pass.substringAfterLast('/')
        return single("$base$random?token=$token&expiry=${System.currentTimeMillis()}", referer)
    }

    private fun originOf(url: String): String =
        runCatching {
            val u = java.net.URI(url)
            "${u.scheme}://${u.host}/"
        }.getOrDefault(url)

    private fun resolveOne(embedUrl: String, pageUrl: String): List<FuckingSessionSource> {
        val html = fetch(embedUrl, pageUrl)?.html ?: return emptyList()
        if (html.isBlank()) return emptyList()

        val normalized = html.replace("\\/", "/").replace("&amp;", "&")
        val doc = Jsoup.parse(normalized, embedUrl)

        val urls = LinkedHashSet<String>()
        doc.select("video source[src], video[src]").forEach { el ->
            el.absUrl("src").takeIf { it.startsWith("http") }?.let(urls::add)
        }
        MEDIA_REGEX.findAll(normalized).forEach { urls.add(it.value) }

        val referer = originOf(embedUrl)
        val usable = urls.filter { url ->
            val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
            IGNORED_HOSTS.none { host.contains(it) }
        }

        return usable.mapIndexed { index, url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = when {
                height > 0 -> "${height}p"
                usable.size == 1 -> "Default"
                else -> "Source ${index + 1}"
            }
            FuckingSessionSource(label = label, url = url, height = height, referer = referer)
        }.distinctBy { it.label }.sortedByDescending { it.height }
    }

    companion object {
        private const val TAG = "FuckingSessionResolver"
    }
}
