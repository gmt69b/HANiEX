package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAccountSettings
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderAjaxResult
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetail
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderDetailActions
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderListPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSearchFilters
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderSource
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.model.PornHoarderTermsPage
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.parser.PornHoarderParser
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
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

    private suspend fun postBody(
        url: String,
        body: RequestBody,
        referer: String,
        xhr: Boolean = true,
    ): String = withContext(Dispatchers.IO) {
        pornHoarderNetwork.get().ensureCookies()
        val builder = Request.Builder()
            .url(url)
            .post(body)
            .header("Referer", referer)
            .header("Accept", if (xhr) "*/*" else "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
        if (xhr) builder.header("X-Requested-With", "XMLHttpRequest")
        pornHoarderNetwork.get().sharedOkHttpClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }

    private suspend fun postForm(
        url: String,
        fields: Map<String, String>,
        referer: String,
        xhr: Boolean = true,
    ): String = postBody(
        url = url,
        body = FormBody.Builder().apply {
            fields.forEach { (key, value) -> add(key, value) }
        }.build(),
        referer = referer,
        xhr = xhr,
    )

    private suspend fun searchWithParams(
        query: String,
        page: Int,
        sort: Int,
        date: Int,
        author: Int,
        servers: Set<Int> = emptySet(),
    ): Result<PornHoarderListPage> = runCatching {
        val body = FormBody.Builder()
            .add("search", query)
            .add("sort", sort.toString())
            .add("date", date.toString())
            .add("author", author.toString())
            .add("page", page.coerceAtLeast(1).toString())
        servers.sorted().forEach { body.add("servers[]", it.toString()) }
        val html = postBody(
            url = PornHoarderConstants.ajaxSearchUrl(),
            body = body.build(),
            referer = "${PornHoarderConstants.BASE_URL}/search/",
        )
        withContext(Dispatchers.Default) {
            PornHoarderParser.parseSearchPage(html, page)
        }
    }

    suspend fun listing(path: String, page: Int): Result<PornHoarderListPage> {
        val clean = path.trim().substringBefore('?')
        if (clean.startsWith("/watchlist")) return watchlist(page)
        if (clean.startsWith("/favourite-videos")) return favouriteVideos(page)
        if (clean.startsWith("/subscriptions")) return subscriptions(page)
        if (path.trim().startsWith("/search")) {
            val params = PornHoarderConstants.pathQueryParams(path)
            val servers = params["servers"].orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet()
            return searchWithParams(
                query = params["search"].orEmpty(),
                page = page,
                sort = params["sort"]?.toIntOrNull() ?: 0,
                date = params["date"]?.toIntOrNull() ?: 0,
                author = params["author"]?.toIntOrNull() ?: 0,
                servers = servers,
            )
        }
        return runCatching {
            val html = fetchHtml(PornHoarderConstants.pagedUrl(path, page))
            withContext(Dispatchers.Default) {
                PornHoarderParser.parseListPage(html, page)
            }
        }
    }

    private suspend fun accountList(
        path: String,
        page: Int,
        label: String,
    ): Result<PornHoarderListPage> = runCatching {
        if (!PornHoarderAuth.isLoggedIn) {
            val session = PornHoarderAuth.checkSession()
            if (session != true) throw IOException("Sign in to view your $label")
        }
        val html = fetchHtml(PornHoarderConstants.pagedUrl(path, page))
        val loginPage = withContext(Dispatchers.Default) {
            val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
            PornHoarderParser.isSignedOutDocument(doc) &&
                doc.selectFirst(".video-list .video") == null
        }
        if (loginPage) {
            // The saved cookie is stale: flip the account state so the list gate appears.
            PornHoarderAuth.logout()
            throw IOException("Sign in to view your $label")
        }
        val parsed = withContext(Dispatchers.Default) { PornHoarderParser.parseListPage(html, page) }
        if (parsed.items.isEmpty() &&
            withContext(Dispatchers.Default) { !PornHoarderParser.isAccountEmptyPage(html) }
        ) {
            throw IOException("Could not read your $label")
        }
        parsed
    }

    /** The signed-in account's watchlist, shown in-app as a normal video list. */
    suspend fun watchlist(page: Int): Result<PornHoarderListPage> =
        accountList("/watchlist/", page, "watchlist")

    /** The signed-in account's favourite videos. */
    suspend fun favouriteVideos(page: Int): Result<PornHoarderListPage> =
        accountList("/favourite-videos/", page, "favourite videos")

    /** Videos from channels the signed-in account is subscribed to. */
    suspend fun subscriptions(page: Int): Result<PornHoarderListPage> =
        accountList("/subscriptions/", page, "subscriptions")

    /** Fetches `/settings/`, which is available signed out for the general preferences. */
    suspend fun sitePreferences(): Result<PornHoarderAccountSettings> = runCatching {
        val html = fetchHtml("${PornHoarderConstants.BASE_URL}/settings/")
        withContext(Dispatchers.Default) {
            PornHoarderParser.parseAccountSettings(html)
        }
    }

    /** Fetches the site's account settings page (general preferences, e-mail, My Feed). */
    suspend fun accountSettings(): Result<PornHoarderAccountSettings> = runCatching {
        val html = fetchHtml("${PornHoarderConstants.BASE_URL}/settings/")
        withContext(Dispatchers.Default) {
            val doc = Jsoup.parse(html, PornHoarderConstants.BASE_URL)
            if (PornHoarderParser.isSignedOutDocument(doc)) {
                throw IOException("Sign in to change account settings")
            }
            PornHoarderParser.parseAccountSettings(html)
        }
    }

    private suspend fun saveSettings(
        fields: Map<String, String>,
        section: String = "",
    ): Result<PornHoarderAjaxResult> = runCatching {
        val html = postForm(
            url = "${PornHoarderConstants.BASE_URL}/settings/",
            fields = fields,
            referer = "${PornHoarderConstants.BASE_URL}/settings/$section",
            xhr = false,
        )
        val result = withContext(Dispatchers.Default) { PornHoarderParser.parseFormMessage(html) }
        if (!result.ok && result.message.contains("logged in", ignoreCase = true)) {
            PornHoarderAuth.logout()
        }
        result
    }

    suspend fun savePreferences(settings: PornHoarderAccountSettings): Result<PornHoarderAjaxResult> =
        saveSettings(
            fields = linkedMapOf(
                "sexual-orientation" to settings.orientation.toString(),
                "theme" to settings.theme.toString(),
                "size" to settings.imageSize.toString(),
                "web_size" to settings.interfaceSize.toString(),
            ),
        )

    /**
     * Changes only the orientation while sending the site's current preferences for the
     * other form fields. Works signed out as well, since `/settings/` exposes the general
     * preferences form to anonymous visitors.
     */
    suspend fun saveOrientation(orientation: Int): Result<PornHoarderAjaxResult> = runCatching {
        val html = fetchHtml("${PornHoarderConstants.BASE_URL}/settings/")
        val current = withContext(Dispatchers.Default) {
            PornHoarderParser.parseAccountSettings(html)
        }
        savePreferences(current.copy(orientation = orientation)).getOrThrow()
    }

    suspend fun saveEmail(email: String): Result<PornHoarderAjaxResult> =
        saveSettings(fields = linkedMapOf("email" to email.trim()), section = "#a_account")

    suspend fun changePassword(
        current: String,
        newPassword: String,
        confirm: String,
    ): Result<PornHoarderAjaxResult> =
        saveSettings(
            fields = linkedMapOf(
                "password" to current,
                "password_new" to newPassword,
                "password_new2" to confirm,
            ),
            section = "#a_account",
        )

    suspend fun saveFeedKeywords(keywords: String): Result<PornHoarderAjaxResult> =
        saveSettings(fields = linkedMapOf("keywords" to keywords), section = "#my_feed")

    /** Uploads the channel avatar or background image (multipart form, field `avatar`/`background`). */
    suspend fun uploadChannelImage(
        field: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<PornHoarderAjaxResult> = runCatching {
        val url = "${PornHoarderConstants.BASE_URL}/channel-settings/"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                field,
                fileName,
                bytes.toRequestBody(mimeType.toMediaTypeOrNull()),
            )
            .build()
        val html = postBody(
            url = url,
            body = body,
            referer = url,
            xhr = false,
        )
        val result = withContext(Dispatchers.Default) { PornHoarderParser.parseFormMessage(html) }
        if (!result.ok && result.message.contains("logged in", ignoreCase = true)) {
            PornHoarderAuth.logout()
        }
        result
    }

    /** Hits the site's logout endpoint, then clears the local cookie session. */
    suspend fun logout() {
        withContext(Dispatchers.IO) {
            runCatching {
                pornHoarderNetwork.get().ensureCookies()
                val request = Request.Builder()
                    .url("${PornHoarderConstants.BASE_URL}/login/?action=logout")
                    .get()
                    .header("Referer", "${PornHoarderConstants.BASE_URL}/settings/")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .build()
                pornHoarderNetwork.get().sharedOkHttpClient.newCall(request).execute().use { response ->
                    response.body?.string()
                }
            }
        }
        PornHoarderAuth.logout()
    }

    suspend fun search(
        query: String,
        page: Int,
        filters: PornHoarderSearchFilters = PornHoarderSearchFilters(),
    ): Result<PornHoarderListPage> =
        searchWithParams(
            query = query,
            page = page,
            sort = filters.sort,
            date = filters.date,
            author = filters.author,
            servers = filters.servers,
        )

    suspend fun terms(path: String, page: Int = 1, fallbackTitle: String = ""): Result<PornHoarderTermsPage> =
        runCatching {
            val html = fetchHtml(PornHoarderConstants.pagedUrl(path, page))
            withContext(Dispatchers.Default) {
                PornHoarderParser.parseTermsPage(html, fallbackTitle, page)
            }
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
        val html = withContext(Dispatchers.IO) {
            pornHoarderNetwork.get().sharedOkHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                response.body?.string().orEmpty()
            }
        }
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
        // A successful login may land back on /login/ (for example via the page's referer), so
        // the login form itself — not the path — is the failure signal. checkSession below is
        // the final check that the cookies actually authenticate.
        if (hasLoginForm) throw PornHoarderLoginException("Sign in failed")
        PornHoarderAuth.onLoginFinished()
        // checkSession is timeout-bounded; an explicit login-page answer fails the sign-in,
        // while a transient network error keeps the just-confirmed login response.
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
                .distinctBy { it.code }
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
