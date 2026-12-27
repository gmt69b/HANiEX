package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAjaxResult
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetailActions
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSource
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTermsPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.parser.PornHoarderParser
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.IOException
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

class PornHoarderLoginException(message: String) : IOException(message)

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
        if (path.trim().startsWith("/watchlist")) return watchlist(page)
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

    /** The signed-in account's watchlist, shown in-app as a normal video list. */
    suspend fun watchlist(page: Int): Result<PornHoarderListPage> = runCatching {
        if (!PornHoarderAuth.isLoggedIn) {
            val session = PornHoarderAuth.checkSession()
            if (session != true) throw IOException("Sign in to view your watchlist")
        }
        val html = fetchHtml(PornHoarderConstants.pagedUrl("/watchlist/", page))
        val loginPage = withContext(Dispatchers.Default) {
            val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
            doc.selectFirst(".video-list .video") == null &&
                doc.selectFirst("input[name=username], input[type=password], .h-captcha") != null
        }
        if (loginPage) throw IOException("Sign in to view your watchlist")
        withContext(Dispatchers.Default) { PornHoarderParser.parseListPage(html, page) }
    }

    /** Reads the current favourite/like button state of a video page without resolving streams. */
    suspend fun detailActions(code: String): Result<PornHoarderDetailActions> = runCatching {
        val html = fetchHtml(PornHoarderConstants.videoUrl(code))
        withContext(Dispatchers.Default) { PornHoarderParser.parseDetailActions(html, code) }
    }

    private fun parseAjax(raw: String): PornHoarderAjaxResult {
        val clean = raw.trim().trimStart('\uFEFF').trim()
        val parts = clean.split("::", limit = 2)
        val code = parts[0].trim()
        val message = parts.getOrNull(1)?.trim().orEmpty()
        return PornHoarderAjaxResult(
            ok = code == "1",
            code = code,
            message = message.takeIf { it.isNotBlank() && !it.startsWith("<") }.orEmpty(),
        )
    }

    private suspend fun accountAction(
        type: String,
        query: String,
        fields: Map<String, String>,
        referer: String,
    ): Result<PornHoarderAjaxResult> = runCatching {
        val url = "${PornHoarderConstants.BASE_URL}/ajax.php?type=$type$query"
        parseAjax(postForm(url, fields, referer))
    }

    suspend fun toggleFavourite(videoId: String, add: Boolean, referer: String): Result<PornHoarderAjaxResult> =
        accountAction(
            type = "favourites",
            query = "&action=${if (add) "add" else "remove"}",
            fields = mapOf("video_id" to videoId),
            referer = referer,
        )

    suspend fun toggleWatchlist(videoId: String, add: Boolean, referer: String): Result<PornHoarderAjaxResult> =
        accountAction(
            type = "watchlist",
            query = "&action=${if (add) "add" else "remove"}",
            fields = mapOf("video_id" to videoId),
            referer = referer,
        )

    suspend fun likeVideo(videoId: String, referer: String): Result<PornHoarderAjaxResult> =
        accountAction(
            type = "thumbs_up",
            query = "",
            fields = mapOf("video_id" to videoId),
            referer = referer,
        )

    suspend fun toggleChannel(
        channelId: String,
        channelType: String,
        add: Boolean,
        referer: String,
    ): Result<PornHoarderAjaxResult> =
        accountAction(
            type = "channel",
            query = "&action=${if (add) "add" else "remove"}&channel_type=${URLEncoder.encode(channelType, "UTF-8")}",
            fields = mapOf("channel_id" to channelId),
            referer = referer,
        )

    /**
     * Signs in with the in-app form: the username/password and the hCaptcha response are posted
     * to the site's own `/login/` endpoint. Success is confirmed through the account page probe.
     */
    suspend fun login(username: String, password: String, captchaToken: String): Result<Unit> = runCatching {
        pornHoarderNetwork.get().ensureCookies()
        val loginUrl = "${PornHoarderConstants.BASE_URL}/login/"
        val form = FormBody.Builder()
            .add("username", username)
            .add("password", password)
            .add("h-captcha-response", captchaToken)
            .add("login", "1")
            .build()
        val request = Request.Builder()
            .url(loginUrl)
            .post(form)
            .header("Referer", loginUrl)
            .header("Origin", PornHoarderConstants.BASE_URL)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        val result = withContext(Dispatchers.IO) {
            pornHoarderNetwork.get().sharedOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val finalPath = response.request.url.encodedPath
                finalPath to response.body?.string().orEmpty()
            }
        }
        val (finalPath, html) = result
        val parsed = withContext(Dispatchers.Default) {
            val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
            val hasLoginForm = doc.selectFirst("input[name=username], input[type=password], .h-captcha") != null
            val error = doc.select(".alert-error, .alert-danger")
                .map { it.text().trim() }
                .firstOrNull { it.isNotBlank() }
                ?: if (hasLoginForm) {
                    doc.select(".alert").map { it.text().trim() }.firstOrNull { it.isNotBlank() }
                } else null
            error to hasLoginForm
        }
        val (error, hasLoginForm) = parsed
        if (!error.isNullOrBlank()) throw PornHoarderLoginException(error)
        if (hasLoginForm || finalPath.contains("/login")) {
            throw PornHoarderLoginException("Sign in failed")
        }
        PornHoarderAuth.onLoginFinished()
        if (PornHoarderAuth.checkSession() == false) {
            PornHoarderAuth.logout()
            throw PornHoarderLoginException("Sign in failed")
        }
    }

    suspend fun detail(code: String): Result<PornHoarderDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(PornHoarderConstants.videoUrl(code))
            PornHoarderParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val resolver = pornHoarderStreamResolver.get()
        var sources = emptyList<PornHoarderSource>()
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
