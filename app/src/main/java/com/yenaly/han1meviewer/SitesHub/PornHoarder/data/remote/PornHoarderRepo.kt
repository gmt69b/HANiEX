package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTermsPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.parser.PornHoarderParser
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PornHoarderRepo @Inject constructor(
    private val pornHoarderNetwork: Lazy<PornHoarderNetwork>,
    private val pornHoarderStreamResolver: Lazy<PornHoarderStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        pornHoarderNetwork.get().ensureCookies()
        val response = pornHoarderNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    private suspend fun postForm(
        url: String,
        fields: Map<String, String>,
        referer: String,
    ): String = withContext(Dispatchers.IO) {
        pornHoarderNetwork.get().ensureCookies()
        val body = FormBody.Builder().apply {
            fields.forEach { (key, value) -> add(key, value) }
        }.build()
        val request = Request.Builder()
            .url(url)
            .post(body)
            .header("Referer", referer)
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Accept", "*/*")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        pornHoarderNetwork.get().sharedOkHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }

    private suspend fun searchWithParams(
        query: String,
        page: Int,
        sort: Int,
        date: Int,
        author: Int,
    ): Result<PornHoarderListPage> = runCatching {
        val fields = linkedMapOf(
            "search" to query,
            "sort" to sort.toString(),
            "date" to date.toString(),
            "author" to author.toString(),
            "page" to page.coerceAtLeast(1).toString(),
        )
        val html = postForm(
            PornHoarderConstants.ajaxSearchUrl(),
            fields,
            "${PornHoarderConstants.BASE_URL}/search/",
        )
        withContext(Dispatchers.Default) {
            PornHoarderParser.parseSearchPage(html, page)
        }
    }

    suspend fun listing(path: String, page: Int): Result<PornHoarderListPage> {
        if (path.trim().startsWith("/search")) {
            val params = PornHoarderConstants.pathQueryParams(path)
            return searchWithParams(
                query = params["search"].orEmpty(),
                page = page,
                sort = params["sort"]?.toIntOrNull() ?: 0,
                date = params["date"]?.toIntOrNull() ?: 0,
                author = params["author"]?.toIntOrNull() ?: 0,
            )
        }
        return runCatching {
            val html = fetchHtml(PornHoarderConstants.pagedUrl(path, page))
            withContext(Dispatchers.Default) {
                PornHoarderParser.parseListPage(html, page)
            }
        }
    }

    suspend fun search(query: String, page: Int): Result<PornHoarderListPage> =
        searchWithParams(query, page, sort = 0, date = 0, author = 0)

    suspend fun terms(path: String, page: Int = 1, fallbackTitle: String = ""): Result<PornHoarderTermsPage> =
        runCatching {
            val html = fetchHtml(PornHoarderConstants.pagedUrl(path, page))
            withContext(Dispatchers.Default) {
                PornHoarderParser.parseTermsPage(html, fallbackTitle, page)
            }
        }

    suspend fun detail(code: String): Result<PornHoarderDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(PornHoarderConstants.videoUrl(code))
            PornHoarderParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val resolver = pornHoarderStreamResolver.get()
        var sources = emptyList<com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSource>()
        val urlToken = code.substringAfter('/', "").trim()
        val tokens = listOf(parsed.playerToken, urlToken)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        for (token in tokens) {
            val resolved = runCatching { resolver.resolve(token, parsed.pageUrl) }
                .getOrDefault(emptyList())
            if (resolved.isNotEmpty()) {
                sources = resolved
                break
            }
        }
        if (sources.isEmpty()) {
            val fallbackServers = parsed.servers
                .filter { it.code != code }
                .distinctBy { it.host.ifBlank { it.label } }
                .take(3)
            for (server in fallbackServers) {
                val candidate = runCatching {
                    val html = fetchHtml(PornHoarderConstants.videoUrl(server.code))
                    PornHoarderParser.parseDetail(html, server.code)
                }.getOrNull() ?: continue
                val candidateToken = candidate.playerToken.ifBlank {
                    server.code.substringAfter('/', "").trim()
                }
                if (candidateToken.isBlank()) continue
                val resolved = runCatching { resolver.resolve(candidateToken, candidate.pageUrl) }
                    .getOrDefault(emptyList())
                if (resolved.isNotEmpty()) {
                    sources = resolved
                    break
                }
            }
        }
        val chosen = sources.maxByOrNull { it.height } ?: sources.firstOrNull()
        rememberReferer(
            code,
            chosen?.referer?.takeIf { it.isNotBlank() } ?: parsed.pageUrl,
        )
        parsed.copy(sources = sources)
    }

    fun rememberReferer(code: String, referer: String) {
        if (referer.isNotBlank()) pornHoarderNetwork.get().rememberStreamReferer(code, referer)
    }

    companion object {
        fun instance(): PornHoarderRepo =
            SiteObjectsEntryPoint.get(applicationContext).pornHoarderRepo()
    }
}
