package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSessionWarmup
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubCategory
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubNotification
import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubAccountParser
import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import java.io.IOException
import dagger.Lazy
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Singleton
class PornHubRepo @Inject constructor(
    private val pornHubNetwork: Lazy<PornHubNetwork>,
) {

    /**
     * One GET with the site cookies applied. If the first attempt fails at the network level
     * (blocked DNS, reset connection) it is repeated once over DNS-over-HTTPS; the original
     * error is reported if that fails too.
     */
    private suspend fun send(
        url: String,
        headers: Map<String, String>,
    ): retrofit2.Response<okhttp3.ResponseBody> {
        val network = pornHubNetwork.get()
        network.ensureCookies()
        return try {
            network.service.getWithHeaders(url, headers)
        } catch (e: IOException) {
            try {
                network.fallbackService().getWithHeaders(url, headers)
            } catch (second: IOException) {
                e.addSuppressed(second)
                throw IOException(describeNetworkError(e), e)
            }
        }
    }

    private fun describeNetworkError(e: IOException): String = when (e) {
        is java.net.UnknownHostException ->
            "Cannot reach Pornhub (DNS lookup failed). The site may be blocked on this network; " +
                "try a VPN, another mirror in the site settings, or private DNS."
        is java.net.SocketTimeoutException ->
            "Pornhub did not answer in time. Check the connection or try another mirror."
        else -> e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
    }

    private fun describeHttp(code: Int): String = when (code) {
        403 -> "HTTP 403: Pornhub refused the request. It may be blocked for your region or IP; try a VPN or another mirror."
        404 -> "HTTP 404: page not found"
        429 -> "HTTP 429: too many requests, wait a moment and retry"
        in 500..599 -> "HTTP $code: Pornhub is having trouble, try again shortly"
        else -> "HTTP $code"
    }

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        // Anonymous installs get the browser cookies once, so no account is needed.
        PornHubSessionWarmup.warmUpIfFirstRun()
        var lastCode = 0
        for (attempt in 0..1) {
            val response = send(url, PornHubConstants.DOCUMENT_HEADERS)
            val code = response.code()
            if (response.isSuccessful) {
                val html = response.body()?.string().orEmpty()
                val finalUrl = response.raw().request.url.toString()
                PornHubParser.detectBlock(html, finalUrl)?.let { throw IOException(it) }
                pornHubNetwork.get().persistSession()
                return@withContext html
            }
            response.errorBody()?.close()
            lastCode = code
            val transient = code == 429 || code in 500..599
            if (!transient) break
            if (attempt == 0) kotlinx.coroutines.delay(700)
        }
        throw IOException(describeHttp(lastCode))
    }

    suspend fun videos(url: String): Result<PornHubListPage> = runCatching {
        val html = fetchHtml(url)
        withContext(Dispatchers.Default) {
            val page = PornHubParser.parseListPage(html, url)
            if (page.items.isEmpty()) {
                // A gate or a changed layout is not an empty list: report it instead of "Nothing here".
                PornHubParser.explainEmpty(html)?.let { throw IOException(it) }
            }
            page
        }
    }

    // ---- signed-in account pages -------------------------------------------------------------

    /** Profile name and the session it was read for, so a different sign-in is not mixed up. */
    @Volatile
    private var usernameCache: Pair<String, String>? = null

    private fun sessionMarker(): String {
        val network = pornHubNetwork.get()
        network.ensureCookies()
        val url = PornHubConstants.BASE_URL.toHttpUrlOrNull() ?: return ""
        return network.cookiesFor(url)
            .firstOrNull { it.name == PornHubConstants.LOGIN_COOKIE }?.value.orEmpty()
    }

    /** The signed-in user's profile name (needed for the favourites URL). */
    suspend fun accountUsername(): Result<String> = runCatching {
        val marker = sessionMarker()
        usernameCache?.takeIf { marker.isNotEmpty() && it.first == marker }
            ?.let { return@runCatching it.second }
        val html = fetchHtml(PornHubConstants.absUrl("/notifications"))
        val name = withContext(Dispatchers.Default) { PornHubAccountParser.parseUsername(html) }
            ?: throw IOException(
                "Pornhub did not recognise your session. Sign out and sign in again from the " +
                    "account page, then retry."
            )
        usernameCache = marker to name
        name
    }

    /** Path of the signed-in user's favourites list. */
    suspend fun favoritesPath(): Result<String> =
        accountUsername().map { "/users/$it/videos/favorites" }

    suspend fun notifications(): Result<List<PornHubNotification>> = runCatching {
        val html = fetchHtml(PornHubConstants.absUrl("/notifications"))
        withContext(Dispatchers.Default) {
            val items = PornHubAccountParser.parseNotifications(html)
            if (items.isEmpty()) {
                PornHubAccountParser.explainNoFeed(html)?.let { throw IOException(it) }
            }
            items
        }
    }

    private suspend fun loadDetail(code: String, pageUrl: String): PornHubDetail {
        val html = fetchHtml(pageUrl)
        val parsed = withContext(Dispatchers.Default) {
            PornHubParser.parseDetail(html, code) ?: throw IOException("Could not read video page")
        }
        return if (parsed.remoteMediaUrls.isEmpty()) parsed else {
            val referer = PornHubConstants.BASE_URL + "/"
            val extra = parsed.remoteMediaUrls.flatMap { fetchRemoteSources(it, pageUrl, referer) }
            parsed.copy(sources = PornHubParser.mergeSources(parsed.sources + extra))
        }
    }

    suspend fun detail(code: String): Result<PornHubDetail> = runCatching {
        val pageUrl = PornHubConstants.videoUrl(code)
        val first = runCatching { loadDetail(code, pageUrl) }
        val firstDetail = first.getOrNull()
        // A page without playable sources (or one that cannot be read) is what the site serves
        // when browser cookies are missing. Take over a real browser session and try once more.
        val unreadable = first.exceptionOrNull()?.message?.contains("read video page") == true
        var retried: PornHubDetail? = null
        if ((firstDetail != null && firstDetail.sources.isEmpty()) || unreadable) {
            if (PornHubSessionWarmup.refresh(pageUrl)) {
                retried = runCatching { loadDetail(code, pageUrl) }.getOrNull()
            }
        }
        val result = when {
            retried != null && (retried.sources.isNotEmpty() || firstDetail == null) -> retried
            firstDetail != null -> firstDetail
            else -> throw (first.exceptionOrNull() ?: IOException("Could not read video page"))
        }
        pornHubNetwork.get().rememberStreamReferer(code, PornHubConstants.BASE_URL + "/")
        result
    }

    /** Performer / channel pages list under `/videos`; fall back to the bare profile if that 404s. */
    suspend fun profileVideos(path: String, orderParam: String): Result<PornHubListPage> {
        val primary = PornHubConstants.listUrl(path, orderParam)
        val first = videos(primary)
        if (first.isSuccess) return first
        val bare = primary.replace("/videos", "")
        return if (bare != primary) videos(bare).let { if (it.isSuccess) it else first } else first
    }

    suspend fun categories(): Result<List<PornHubCategory>> = runCatching {
        val html = fetchHtml(PornHubConstants.absUrl("/categories"))
        withContext(Dispatchers.Default) { PornHubParser.parseCategories(html) }
    }

    /** Pages of comments for a video. [popular] false = newest first. */
    suspend fun comments(detail: PornHubDetail, popular: Boolean, page: Int): Result<List<PornHubComment>> =
        runCatching {
            if (detail.commentId.isBlank() || detail.commentToken.isBlank()) return@runCatching emptyList()
            val token = java.net.URLEncoder.encode(detail.commentToken, "UTF-8")
            val url = PornHubConstants.absUrl(
                "/comment/show?id=${detail.commentId}&popular=${if (popular) 1 else 0}" +
                    "&page=$page&what=video&token=$token"
            )
            val body = withContext(Dispatchers.IO) {
                val response = send(
                    url,
                    mapOf("Referer" to detail.pageUrl, "X-Requested-With" to "XMLHttpRequest"),
                )
                if (!response.isSuccessful) throw IOException(describeHttp(response.code()))
                response.body()?.string().orEmpty()
            }
            withContext(Dispatchers.Default) { PornHubParser.parseCommentsHtml(body) }
        }

    /** Official captions, when the video has them. */
    suspend fun captions(detail: PornHubDetail): Result<List<SubtitleCue>> = runCatching {
        if (detail.captionsUrl.isBlank()) return@runCatching emptyList()
        val raw = withContext(Dispatchers.IO) {
            val response = send(detail.captionsUrl, mapOf("Referer" to detail.pageUrl))
            if (!response.isSuccessful) throw IOException(describeHttp(response.code()))
            response.body()?.string().orEmpty()
        }
        withContext(Dispatchers.Default) { PornHubParser.parseCaptions(raw) }
    }

    /** `get_media` endpoints answer with a JSON array of {format, quality, videoUrl}. */
    private suspend fun fetchRemoteSources(
        mediaUrl: String,
        pageUrl: String,
        referer: String,
    ) = runCatching {
        withContext(Dispatchers.IO) {
            val response = send(
                mediaUrl,
                mapOf(
                    "Referer" to pageUrl,
                    "Accept" to "application/json, text/javascript, */*; q=0.01",
                    "X-Requested-With" to "XMLHttpRequest",
                ),
            )
            if (!response.isSuccessful) throw IOException(describeHttp(response.code()))
            val body = response.body()?.string().orEmpty()
            val array = Json.parseToJsonElement(body) as? JsonArray ?: throw IOException("Bad media list")
            PornHubParser.parseDefinitions(array, referer).sources
        }
    }.getOrDefault(emptyList())

    companion object {
        fun instance(): PornHubRepo = SiteObjectsEntryPoint.get(applicationContext).pornHubRepo()
    }
}
