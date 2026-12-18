package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountEpisode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountInfo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountPage
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaNotSignedInException
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaSessionCheck
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.SeriesCard
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.parser.HentaiMamaAccountParser
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.parser.HentaiMamaSeriesCardParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import dagger.Lazy
import java.io.IOException

class HentaiMamaAjaxRejectedException : IOException("Request rejected")

@Singleton
class HentaiMamaAccountRepo @Inject constructor(
    private val hentaiMamaNetwork: Lazy<HentaiMamaNetwork>,
) {

    @Volatile
    private var cached: HentaiMamaAccountInfo? = null

    val accountUrl: String get() = "${hentaiMamaNetwork.get().baseUrl.trimEnd('/')}/my-account/"

    fun invalidate() {
        cached = null
    }

    suspend fun checkSession(): HentaiMamaSessionCheck = withContext(Dispatchers.IO) {
        try {
            val info = loadAccount()
            if (info == null) {
                HentaiMamaSessionCheck.LoggedOut
            } else {
                HentaiMamaSessionCheck.LoggedIn(info)
            }
        } catch (e: Exception) {
            Log.w(TAG, "checkSession failed", e)
            HentaiMamaSessionCheck.Unknown(e)
        }
    }

    private fun loadAccount(): HentaiMamaAccountInfo? {
        val client = hentaiMamaNetwork.get().sharedOkHttpClient
        val request = Request.Builder().url(accountUrl).get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body.string()
            val info = HentaiMamaAccountParser.parseAccount(body, hentaiMamaNetwork.get().baseUrl)
            cached = info
            return info
        }
    }

    suspend fun getAccount(forceRefresh: Boolean = false): Result<HentaiMamaAccountInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!forceRefresh) cached?.let { return@runCatching it }
                loadAccount() ?: throw HentaiMamaNotSignedInException()
            }
        }

    private fun postAjax(action: String, nonce: String, params: Map<String, String>): JSONObject {
        val form = FormBody.Builder().add("action", action).add("nonce", nonce)
        params.forEach { (k, v) -> form.add(k, v) }
        val request = Request.Builder()
            .url(hentaiMamaNetwork.get().apiUrl)
            .post(form.build())
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", hentaiMamaNetwork.get().baseUrl.trimEnd('/'))
            .header("Referer", accountUrl)
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .build()
        hentaiMamaNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            val text = resp.body.string()
            if (resp.code == 403 || text.trim() == "-1" || text.trim() == "0") {
                // Rejected: expired nonce / block. Says nothing about the login by itself.
                throw HentaiMamaAjaxRejectedException()
            }
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return JSONObject(text)
        }
    }

    private suspend fun ajax(action: String, params: Map<String, String>): JSONObject =
        withContext(Dispatchers.IO) {
            var info = cached ?: loadAccount() ?: throw HentaiMamaNotSignedInException()
            var json = runCatching { postAjax(action, info.nonce, params) }
            if (json.isFailure || json.getOrNull()?.optBoolean("success") != true) {
                // The account page loads, so the user is still signed in. Only a missing account
                // page means signed out; a rejected request after a fresh nonce is just an error.
                info = loadAccount() ?: throw HentaiMamaNotSignedInException()
                json = runCatching { postAjax(action, info.nonce, params) }
            }
            json.getOrElse { e ->
                if (e is HentaiMamaAjaxRejectedException) throw IOException("Request was rejected, please try again", e)
                throw e
            }.also {
                if (!it.optBoolean("success")) {
                    error(it.optString("data").ifBlank { "Request failed" })
                }
            }
        }

    suspend fun getFavoriteSeries(
        page: Int,
        sort: String,
    ): Result<HentaiMamaAccountPage<SeriesCard>> = runCatching {
        val data = ajax("dt_acc_fav", favParams("series", page, sort)).getJSONObject("data")
        val html = data.optString("html")
        HentaiMamaAccountPage(
            items = HentaiMamaSeriesCardParser.parseCards(html, hentaiMamaNetwork.get().baseUrl),
            page = data.optInt("page", page),
            hasNext = data.optBoolean("has_next"),
        )
    }

    suspend fun getFavoriteEpisodes(
        page: Int,
        sort: String,
    ): Result<HentaiMamaAccountPage<HentaiMamaAccountEpisode>> = runCatching {
        val data = ajax("dt_acc_fav", favParams("episodes", page, sort)).getJSONObject("data")
        HentaiMamaAccountPage(
            items = HentaiMamaAccountParser.parseEpisodes(
                data.optString("html"), hentaiMamaNetwork.get().baseUrl,
            ),
            page = data.optInt("page", page),
            hasNext = data.optBoolean("has_next"),
        )
    }

    private fun favParams(tab: String, page: Int, sort: String) = mapOf(
        "user" to (cached?.userId.orEmpty()),
        "tab" to tab,
        "page" to page.toString(),
        "per" to PER_PAGE.toString(),
        "layout" to "details",
        "sort" to sort,
    )

    suspend fun getHistory(page: Int): Result<HentaiMamaAccountPage<HentaiMamaAccountEpisode>> =
        runCatching {
            val data = ajax(
                "dt_acc_history",
                mapOf("page" to page.toString(), "sort" to "last", "rev" to "1", "from" to ""),
            ).getJSONObject("data")
            HentaiMamaAccountPage(
                items = HentaiMamaAccountParser.parseEpisodes(
                    data.optString("html"), hentaiMamaNetwork.get().baseUrl,
                ),
                page = data.optInt("page", page),
                hasNext = data.optBoolean("has_next"),
            )
        }

    suspend fun clearHistory(): Result<String> = runCatching {
        ajax("dt_acc_history_clear", emptyMap()).getJSONObject("data").optString("message")
    }

    suspend fun setHistoryPaused(paused: Boolean): Result<Boolean> = runCatching {
        ajax("dt_acc_history_pause", mapOf("paused" to if (paused) "1" else "0"))
            .getJSONObject("data").optBoolean("paused", paused)
    }

    suspend fun setFavoritesPublic(type: String, public: Boolean): Result<Boolean> = runCatching {
        ajax("dt_acc_privacy", mapOf("type" to type, "public" to if (public) "1" else "0"))
            .getJSONObject("data").optBoolean("public", public)
    }

    suspend fun toggleFavorite(postId: Int, buttonNonce: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!HentaiMamaCookieJar.hasSession(hentaiMamaNetwork.get().hostName())) {
                    throw HentaiMamaNotSignedInException()
                }
                val form = FormBody.Builder()
                    .add("action", "process_simple_like")
                    .add("post_id", postId.toString())
                    .add("nonce", buttonNonce)
                    .add("is_comment", "0")
                    .build()
                val request = Request.Builder()
                    .url(hentaiMamaNetwork.get().apiUrl)
                    .post(form)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", hentaiMamaNetwork.get().baseUrl)
                    .build()
                hentaiMamaNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val json = JSONObject(resp.body.string())
                    invalidate()
                    json.optString("status") != "unliked"
                }
            }
        }

    suspend fun signOutRemote() = withContext(Dispatchers.IO) {
        runCatching {
            val url = (cached ?: loadAccount())?.logoutUrl ?: return@runCatching
            val request = Request.Builder().url(url).get().build()
            hentaiMamaNetwork.get().sharedOkHttpClient.newCall(request).execute().close()
        }.onFailure { Log.w(TAG, "remote sign-out failed", it) }
        invalidate()
    }

    companion object {
        private const val TAG = "HentaiMamaAccountRepo"
        const val PER_PAGE = 18

    }
}
