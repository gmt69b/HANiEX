package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyCategory
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyDetail
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinyListPage
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.parser.CandidShinyParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import dagger.Lazy
import android.util.Log
import com.yenaly.han1meviewer.util.logHost

@Singleton
class CandidShinyRepo @Inject constructor(
    private val candidShinyNetwork: Lazy<CandidShinyNetwork>,
    private val candidShinyStreamResolver: Lazy<CandidShinyStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = fetchPage(url).first

    private suspend fun fetchPage(url: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val response = candidShinyNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        val finalUrl = response.raw().request.url.toString()
        (response.body()?.string().orEmpty()) to finalUrl
    }

    suspend fun listing(path: String, page: Int): Result<CandidShinyListPage> = runCatching {
        withContext(Dispatchers.Default) {
            CandidShinyParser.parseListPage(fetchHtml(CandidShinyConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<CandidShinyListPage> = runCatching {
        if (page > 1) return@runCatching CandidShinyListPage(emptyList(), false)
        val html = withContext(Dispatchers.IO) {
            val response = candidShinyNetwork.get().service
                .search(CandidShinyConstants.SEARCH_URL, query.trim())
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
            response.body()?.string().orEmpty()
        }
        withContext(Dispatchers.Default) { CandidShinyParser.parseListPage(html) }
    }

    suspend fun categories(): Result<List<CandidShinyCategory>> = runCatching {
        withContext(Dispatchers.Default) {
            val fromHome = CandidShinyParser.parseCategories(fetchHtml(CandidShinyConstants.HOME_URL))
            fromHome.ifEmpty {
                CandidShinyParser.parseCategories(fetchHtml(CandidShinyConstants.CATEGORIES_URL))
            }
        }
    }

    private fun logImpression(code: String, listUrl: String) {
        val id = CandidShinyConstants.idOf(code).ifBlank { return }
        runCatching {
            val body = okhttp3.FormBody.Builder().add("i[0]", id).build()
            val request = Request.Builder()
                .url(CandidShinyConstants.BASE_URL + "/l.php")
                .header("Referer", listUrl)
                .header("Origin", CandidShinyConstants.BASE_URL)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "*/*")
                .post(body)
                .build()
            candidShinyNetwork.get().noRedirectClient.newCall(request).execute().close()
        }.onFailure { Log.w(TAG, "l.php failed", it) }
    }

    private fun isSiteHost(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
        return CandidShinyConstants.HOSTNAME.any { host == it || host.endsWith(".$it") }
    }

    private fun embedIdIn(url: String): String? {
        CandidShinyConstants.streamIdOf(url)?.let { return it }
        var text = url
        repeat(2) {
            text = runCatching { java.net.URLDecoder.decode(text, "UTF-8") }.getOrDefault(text)
            CandidShinyConstants.streamIdOf(text)?.let { return it }
        }
        return null
    }

    private fun describeHop(url: String): String {
        val u = url.toHttpUrlOrNull() ?: return url.logHost()
        return u.host + (if (u.querySize > 0) " ?" + u.queryParameterNames.joinToString(",") else "")
    }

    private fun Request.Builder.browserNavigation(referer: String, sameSite: Boolean): Request.Builder =
        header("Referer", referer)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Upgrade-Insecure-Requests", "1")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", if (sameSite) "same-origin" else "cross-site")
            .header("Sec-Fetch-User", "?1")

    private suspend fun fetchDetailPage(code: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val url = CandidShinyConstants.videoUrl(code)
        val cat = CandidShinyConstants.categoryOf(code)
        val listUrl = CandidShinyConstants.BASE_URL + if (cat.isEmpty()) "/" else "/$cat/"
        val client = candidShinyNetwork.get().noRedirectClient
        var chain = ""
        repeat(2) { attempt ->
            logImpression(code, listUrl)
            if (attempt > 0) kotlinx.coroutines.delay(1_500)
            var current = url
            var referer = listUrl
            val hops = StringBuilder()
            for (hop in 0 until MAX_REDIRECTS) {
                val request = Request.Builder().url(current)
                    .browserNavigation(referer, isSiteHost(current) && isSiteHost(referer))
                    .build()
                val next: String? = client.newCall(request).execute().use { response ->
                    val location = response.header("Location")
                    if (response.code in REDIRECT_CODES && !location.isNullOrBlank()) {
                        return@use response.request.url.resolve(location)?.toString()
                            ?: throw IOException("Bad redirect")
                    }
                    if (!response.isSuccessful) {
                        throw CandidShinyHostException(
                            CandidShinyConstants.hostOf(current),
                            response.code,
                        )
                    }
                    val body = response.body.string()
                    if (isSiteHost(current) || embedIdIn(current) != null) {
                        return@withContext body to current
                    }
                    hops.append(" -> ${describeHop(current)} (HTTP 200)")
                    // An intermediate page may carry the player (or a JS/meta redirect) itself.
                    CandidShinyConstants.findEmbedUrls(body).firstOrNull()?.let {
                        return@withContext "" to it
                    }
                    CandidShinyConstants.findExternalEmbedUrls(body).firstOrNull()?.let {
                        return@withContext "" to it
                    }
                    null
                }
                if (next == null) break
                hops.append(if (hops.isEmpty()) describeHop(next) else " -> ${describeHop(next)}")
                val embedId = embedIdIn(next)
                if (embedId != null) {
                    val embed = CandidShinyConstants.embedUrl(embedId)
                    Log.i(TAG, "detail: embed found via ${hops}")
                    return@withContext "" to embed
                }
                if (CandidShinyConstants.isExternalEmbedUrl(next)) {
                    Log.i(TAG, "detail: external embed found via ${hops}")
                    return@withContext "" to next
                }
                referer = if (isSiteHost(next)) current else current.substringBefore('?').let {
                    it.toHttpUrlOrNull()?.let { u -> "${u.scheme}://${u.host}/" } ?: it
                }
                current = next
            }
            chain = hops.toString()
            Log.w(TAG, "detail: no embed (attempt ${attempt + 1}): $chain")
        }
        throw IOException("Site blocked the request:$chain")
    }

    suspend fun detail(code: String): Result<CandidShinyDetail> = runCatching {
        val resolver = candidShinyStreamResolver.get()
        val (html, finalUrl) = try {
            fetchDetailPage(code)
        } catch (e: CandidShinyHostException) {
            throw IOException(resolver.describe(e), e)
        }
        val parsed = withContext(Dispatchers.Default) {
            CandidShinyParser.parseDetail(html, code, finalUrl)
                ?: throw IOException("Could not read video page")
        }
        Log.i(TAG, "detail: final=${finalUrl.logHost()} embeds=${parsed.embeds.size}")
        val resolved = withContext(Dispatchers.IO) {
            resolver.resolve(parsed.embeds, parsed.pageUrl)
        }
        val sources = resolved.sources
        Log.i(TAG, "detail: sources=${sources.size} error=${resolved.error.isNotEmpty()}")
        sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            candidShinyNetwork.get().rememberStreamReferer(code, it)
        }
        // Redirect-only detail pages have no <h1>; use the player page's own title instead of
        // the generic "Voyeur rqcD" placeholder.
        val title = resolved.title.takeIf {
            it.isNotBlank() && parsed.title == CandidShinyConstants.fallbackTitle(code)
        } ?: parsed.title
        parsed.copy(title = title, sources = sources, streamError = resolved.error)
    }

    companion object {
        private const val TAG = "CandidShinyRepo"
        private const val MAX_REDIRECTS = 6
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun instance(): CandidShinyRepo = SiteObjectsEntryPoint.get(applicationContext).candidShinyRepo()
    }
}
