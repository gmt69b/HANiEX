package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSessionWarmup
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubCategory
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubChannel
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubNotification
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPlaylist
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubGifPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubPerformerPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubProfile
import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubAccountParser
import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import java.io.IOException
import dagger.Lazy
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The site answered, but with a page that is not the real one (security check, age gate, no cards,
 * session not recognised). Usually stale browser cookies, so the repo reloads the site in a
 * WebView and tries once more before reporting it.
 */
class PornHubDegradedPageException(message: String) : IOException(message)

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
        // Fresh browser cookies (synced from the WebView, re-warmed when stale), signed in or not.
        PornHubSessionWarmup.prepare()
        var lastCode = 0
        for (attempt in 0..1) {
            val response = send(url, PornHubConstants.DOCUMENT_HEADERS)
            val code = response.code()
            if (response.isSuccessful) {
                val html = response.body()?.string().orEmpty()
                val finalUrl = response.raw().request.url.toString()
                PornHubParser.detectBlock(html, finalUrl)?.let { throw PornHubDegradedPageException(it) }
                pornHubNetwork.get().persistSession()
                return@withContext html
            }
            response.errorBody()?.close()
            lastCode = code
            val transient = code == 429 || code in 500..599
            if (!transient) break
            if (attempt == 0) kotlinx.coroutines.delay(700)
        }
        if (lastCode == 403) throw PornHubDegradedPageException(describeHttp(lastCode))
        throw IOException(describeHttp(lastCode))
    }

    /**
     * Runs [block]; if the site answered with a degraded page, takes over a fresh browser
     * session (invisible WebView) and runs it once more. Fixes pages that only worked after
     * signing in again.
     */
    private suspend fun <T> healed(url: String, block: suspend () -> T): T = try {
        block()
    } catch (e: PornHubDegradedPageException) {
        if (PornHubSessionWarmup.refresh(url)) block() else throw e
    }

    private suspend fun loadList(url: String): PornHubListPage {
        val html = fetchHtml(url)
        return withContext(Dispatchers.Default) {
            val page = PornHubParser.parseListPage(html, url)
            if (page.items.isEmpty()) {
                // A gate or a changed layout is not an empty list: report it instead of "Nothing here".
                PornHubParser.explainEmpty(html)?.let { throw PornHubDegradedPageException(it) }
            }
            page
        }
    }

    suspend fun videos(url: String): Result<PornHubListPage> = runCatching {
        healed(url) { loadList(url) }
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
        val notificationsUrl = PornHubConstants.absUrl("/notifications")
        val name = healed(notificationsUrl) {
            val html = fetchHtml(notificationsUrl)
            withContext(Dispatchers.Default) { PornHubAccountParser.parseUsername(html) }
                ?: throw PornHubDegradedPageException(
                    "Pornhub did not recognise your session. Sign out and sign in again from the " +
                        "account page, then retry."
                )
        }
        usernameCache = marker to name
        name
    }

    /** Path of the signed-in user's favourites list. */
    suspend fun favoritesPath(): Result<String> =
        accountUsername().map { "/users/$it/videos/favorites" }

    suspend fun notifications(): Result<List<PornHubNotification>> = runCatching {
        val url = PornHubConstants.absUrl("/notifications")
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) {
                val items = PornHubAccountParser.parseNotifications(html)
                if (items.isEmpty()) {
                    PornHubAccountParser.explainNoFeed(html)?.let { throw PornHubDegradedPageException(it) }
                }
                items
            }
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
        // A page without playable sources, without its info block (uploader, tags, token) or one
        // that cannot be read is what the site serves when browser cookies are stale or missing.
        // Take over a real browser session and try once more.
        val failure = first.exceptionOrNull()
        val unreadable = failure?.message?.contains("read video page") == true ||
            failure is PornHubDegradedPageException
        var retried: PornHubDetail? = null
        if ((firstDetail != null && firstDetail.looksIncomplete()) || unreadable) {
            if (PornHubSessionWarmup.refresh(pageUrl)) {
                retried = runCatching { loadDetail(code, pageUrl) }.getOrNull()
            }
        }
        val result = when {
            retried != null && (firstDetail == null || retried.completeness() >= firstDetail.completeness()) -> retried
            firstDetail != null -> firstDetail
            else -> throw (first.exceptionOrNull() ?: IOException("Could not read video page"))
        }
        pornHubNetwork.get().rememberStreamReferer(code, PornHubConstants.BASE_URL + "/")
        result
    }

    private fun PornHubDetail.hasInfoBlock(): Boolean =
        uploader != null || models.isNotEmpty() || categories.isNotEmpty() || tags.isNotEmpty() ||
            views.isNotBlank()

    private fun PornHubDetail.looksIncomplete(): Boolean =
        sources.isEmpty() || !hasInfoBlock() || (PornHubAuth.isLoggedIn && !isLoggedIn)

    private fun PornHubDetail.completeness(): Int =
        (if (sources.isNotEmpty()) 4 else 0) + (if (hasInfoBlock()) 2 else 0) +
            (if (token.isNotBlank()) 1 else 0) + (if (PornHubAuth.isLoggedIn == isLoggedIn) 1 else 0)

    /** Performer / channel pages list under `/videos`; fall back to the bare profile if that 404s. */
    suspend fun profileVideos(path: String, orderParam: String): Result<PornHubListPage> {
        val primary = PornHubConstants.listUrl(path, orderParam)
        val first = videos(primary)
        if (first.isSuccess) return first
        val bare = primary.replace("/videos", "")
        return if (bare != primary) videos(bare).let { if (it.isSuccess) it else first } else first
    }

    /** Header, bio and details of a performer / channel; they live on the profile's overview page. */
    suspend fun profile(path: String): Result<PornHubProfile> = runCatching {
        val url = PornHubConstants.absUrl(PornHubConstants.profileRoot(path))
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) {
                PornHubParser.parseProfile(org.jsoup.Jsoup.parse(html, PornHubConstants.BASE_URL))
                    ?: throw PornHubDegradedPageException(
                        PornHubParser.explainEmpty(html) ?: "Could not read this profile."
                    )
            }
        }
    }

    /** One page of a performer's GIFs (`/model/name/gifs`). */
    suspend fun gifs(url: String): Result<PornHubGifPage> = runCatching {
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) { PornHubParser.parseGifPage(html, url) }
        }
    }

    /** One page of the `/pornstars` index. */
    suspend fun performers(url: String): Result<PornHubPerformerPage> = runCatching {
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) {
                PornHubParser.parsePerformerPage(html, url).also { page ->
                    if (page.items.isEmpty()) {
                        PornHubParser.explainEmpty(html)?.let { throw PornHubDegradedPageException(it) }
                    }
                }
            }
        }
    }

    /** Subscribe from a profile header, where there is no video [PornHubDetail] to take from. */
    suspend fun setProfileSubscribed(
        channel: PornHubChannel,
        subscribe: Boolean,
        referer: String,
    ): Result<PornHubChannel> = runCatching {
        val url = if (subscribe) channel.subscribeUrl else channel.unsubscribeUrl
        if (url.isBlank()) throw IOException(SIGN_IN_REQUIRED)
        val answer = postRaw(
            url,
            ByteArray(0).toRequestBody(null),
            referer,
            mapOf("X-Requested-With" to "XMLHttpRequest"),
        )
        val next = (answer?.get("link") as? JsonPrimitive)?.contentOrNull
            ?.takeIf { it.isNotBlank() }?.let { PornHubConstants.absUrl(it) }
        channel.copy(
            isSubscribed = subscribe,
            subscribeUrl = if (!subscribe && next != null) next else channel.subscribeUrl,
            unsubscribeUrl = if (subscribe && next != null) next else channel.unsubscribeUrl,
        )
    }

    suspend fun categories(): Result<List<PornHubCategory>> = runCatching {
        val url = PornHubConstants.absUrl("/categories")
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) {
                PornHubParser.parseCategories(html).ifEmpty {
                    throw PornHubDegradedPageException("Pornhub answered with a page without categories")
                }
            }
        }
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

    // ---- account actions on the watch page ----------------------------------------------------

    private val jsonType = "application/json".toMediaType()

    private suspend fun postJson(
        url: String,
        body: JsonObject,
        referer: String,
    ): JsonObject? = postRaw(url, body.toString().toRequestBody(jsonType), referer)

    /** One signed-in POST; [payload] may be empty. Answers the parsed JSON object, if any. */
    private suspend fun postRaw(
        url: String,
        payload: RequestBody,
        referer: String,
        extraHeaders: Map<String, String> = emptyMap(),
    ): JsonObject? = withContext(Dispatchers.IO) {
        val network = pornHubNetwork.get()
        network.ensureCookies()
        val headers = mapOf(
            "Referer" to referer,
            "Origin" to PornHubConstants.BASE_URL,
            "Accept" to "application/json, text/plain, */*",
            "Accept-Language" to "en-US,en;q=0.9",
        ) + extraHeaders
        val response = try {
            network.service.post(url, payload, headers)
        } catch (e: IOException) {
            try {
                network.fallbackService().post(url, payload, headers)
            } catch (second: IOException) {
                e.addSuppressed(second)
                throw IOException(describeNetworkError(e), e)
            }
        }
        val text = (if (response.isSuccessful) response.body() else response.errorBody())
            ?.string().orEmpty()
        val parsed = runCatching { Json.parseToJsonElement(text) }.getOrNull()
        if (!response.isSuccessful) {
            // Validation errors come back as [{"field":..., "message":...}].
            val detail = (parsed as? JsonArray)?.firstNotNullOfOrNull {
                (it as? JsonObject)?.get("message")?.let { m -> (m as? JsonPrimitive)?.contentOrNull }
            } ?: ((parsed as? JsonObject)?.get("message") as? JsonPrimitive)?.contentOrNull
            throw IOException(detail ?: describeHttp(response.code()))
        }
        network.persistSession()
        val obj = parsed as? JsonObject
        val ok = obj?.get("success")?.let { (it as? JsonPrimitive)?.contentOrNull }
        if (ok != null && (ok == "0" || ok.equals("false", true) || ok.equals("error", true) ||
                ok.equals("fail", true))
        ) {
            throw IOException(
                ((obj?.get("message") as? JsonPrimitive)?.contentOrNull)?.takeIf { it.isNotBlank() }
                    ?: "The site refused the request"
            )
        }
        obj
    }

    private fun requireAccount(detail: PornHubDetail) {
        if (detail.token.isBlank() || detail.videoId.isBlank() || !detail.isLoggedIn) {
            throw IOException(SIGN_IN_REQUIRED)
        }
    }

    private fun numeric(value: String): JsonPrimitive =
        value.toLongOrNull()?.let { JsonPrimitive(it) } ?: JsonPrimitive(value)

    /** Like ([like] true) or dislike a video. */
    suspend fun rateVideo(detail: PornHubDetail, like: Boolean): Result<Unit> = runCatching {
        requireAccount(detail)
        val url = PornHubConstants.absUrl("/api/v1/video/rate?token=${detail.token}")
        postJson(
            url,
            buildJsonObject {
                put("id", numeric(detail.videoId))
                put("current", JsonPrimitive(if (like) detail.likes else detail.dislikes))
                put("value", JsonPrimitive(if (like) 1 else 0))
                put("token", detail.token)
                put("vkey", detail.code)
            },
            detail.pageUrl,
        )
        Unit
    }

    /** Adds / removes the favourite; returns whether it is a favourite afterwards. */
    suspend fun toggleFavourite(detail: PornHubDetail, currentlyFavourite: Boolean): Result<Boolean> =
        runCatching {
            requireAccount(detail)
            val answer = postJson(
                PornHubConstants.absUrl("/video/favourite"),
                buildJsonObject {
                    put("toggle", if (currentlyFavourite) "1" else "0")
                    put("id", numeric(detail.videoId))
                    put("token", detail.token)
                    put("vkey", detail.code)
                },
                detail.pageUrl,
            )
            when ((answer?.get("action") as? JsonPrimitive)?.contentOrNull) {
                "add" -> true
                "remove" -> false
                else -> !currentlyFavourite
            }
        }

    suspend fun addToWatchLater(detail: PornHubDetail): Result<Unit> = runCatching {
        requireAccount(detail)
        postJson(
            PornHubConstants.absUrl("/api/v2/playlist/video_add_watchlater"),
            buildJsonObject {
                put("vid", numeric(detail.videoId))
                put("token", detail.token)
            },
            detail.pageUrl,
        )
        Unit
    }

    suspend fun addToPlaylist(detail: PornHubDetail, playlistId: String): Result<Unit> = runCatching {
        requireAccount(detail)
        postJson(
            PornHubConstants.absUrl("/api/v2/playlist/video"),
            buildJsonObject {
                put("pid", numeric(playlistId))
                put("vid", numeric(detail.videoId))
                put("token", detail.token)
            },
            detail.pageUrl,
        )
        Unit
    }

    /** The signed-in user's own playlists. */
    suspend fun userPlaylists(): Result<List<PornHubPlaylist>> = runCatching {
        val name = accountUsername().getOrThrow()
        val url = PornHubConstants.absUrl("/users/$name/playlists")
        healed(url) {
            val html = fetchHtml(url)
            withContext(Dispatchers.Default) { PornHubParser.parsePlaylists(html) }
        }
    }

    /** Flags the video. The site takes a free-text reason together with the "other" category. */
    suspend fun reportVideo(detail: PornHubDetail, reason: String): Result<Unit> = runCatching {
        requireAccount(detail)
        postJson(
            PornHubConstants.absUrl("/video/flag?token=${detail.token}"),
            buildJsonObject {
                put("timestamp", JsonPrimitive(0))
                put("id", numeric(detail.videoId))
                put("value", JsonPrimitive(5))
                put("reason", reason)
            },
            detail.pageUrl,
        )
        Unit
    }

    /**
     * Subscribes to ([subscribe] true) or unsubscribes from the uploader of the open video, using
     * the endpoints the watch page itself gives for its subscribe button. Answers the channel with
     * its new state; the site's answer carries a fresh link for the opposite action.
     */
    suspend fun setSubscribed(
        detail: PornHubDetail,
        channel: PornHubChannel,
        subscribe: Boolean,
    ): Result<PornHubChannel> = runCatching {
        val url = if (subscribe) channel.subscribeUrl else channel.unsubscribeUrl
        if (!detail.isLoggedIn || url.isBlank()) throw IOException(SIGN_IN_REQUIRED)
        val answer = postRaw(
            url,
            ByteArray(0).toRequestBody(null),
            detail.pageUrl,
            mapOf("X-Requested-With" to "XMLHttpRequest"),
        )
        val next = (answer?.get("link") as? JsonPrimitive)?.contentOrNull
            ?.takeIf { it.isNotBlank() }?.let { PornHubConstants.absUrl(it) }
        channel.copy(
            isSubscribed = subscribe,
            subscribeUrl = if (!subscribe && next != null) next else channel.subscribeUrl,
            unsubscribeUrl = if (subscribe && next != null) next else channel.unsubscribeUrl,
        )
    }

    /** Up ([up] true) or down vote on a comment. */
    suspend fun rateComment(detail: PornHubDetail, comment: PornHubComment, up: Boolean): Result<Unit> =
        runCatching {
            requireAccount(detail)
            postJson(
                PornHubConstants.absUrl("/api/v1/comment/${comment.id}/rate?token=${detail.token}"),
                buildJsonObject {
                    put("current", comment.upvotes.toString())
                    put("type", "Video")
                    put("itemId", detail.videoId)
                    put("id", comment.id)
                    put("value", JsonPrimitive(if (up) 1 else -1))
                },
                detail.pageUrl,
            )
            Unit
        }

    suspend fun reportComment(detail: PornHubDetail, comment: PornHubComment): Result<Unit> =
        runCatching {
            requireAccount(detail)
            postJson(
                PornHubConstants.absUrl("/api/v1/comment/report"),
                buildJsonObject {
                    put("id", comment.id)
                    put("type", "Video")
                    put("report_type", "1")
                    put("token", detail.token)
                },
                detail.pageUrl,
            )
            Unit
        }

    companion object {
        const val SIGN_IN_REQUIRED = "Sign in to your Pornhub account to use this."
        fun instance(): PornHubRepo = SiteObjectsEntryPoint.get(applicationContext).pornHubRepo()
    }
}
