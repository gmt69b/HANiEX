package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDDetail
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDListPage
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDVote
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.model.XXXParodyHDTermsPage
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.parser.XXXParodyHDParser
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XXXParodyHDRepo @Inject constructor(
    private val xxxParodyHdNetwork: Lazy<XXXParodyHDNetwork>,
    private val xxxParodyHdStreamResolver: Lazy<XXXParodyHDStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = xxxParodyHdNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<XXXParodyHDListPage> = runCatching {
        withContext(Dispatchers.Default) {
            XXXParodyHDParser.parseListPage(
                fetchHtml(XXXParodyHDConstants.pagedUrl(path, page))
            )
        }
    }

    suspend fun search(query: String, page: Int): Result<XXXParodyHDListPage> = runCatching {
        withContext(Dispatchers.Default) {
            XXXParodyHDParser.parseListPage(
                fetchHtml(XXXParodyHDConstants.searchUrl(query, page))
            )
        }
    }

    suspend fun terms(
        path: String,
        letter: String? = null,
        sort: String? = null,
        search: String? = null,
    ): Result<XXXParodyHDTermsPage> = runCatching {
        withContext(Dispatchers.Default) {
            XXXParodyHDParser.parseTermsPage(
                fetchHtml(XXXParodyHDConstants.termsUrl(path, letter, sort, search))
            )
        }
    }

    suspend fun detail(code: String): Result<XXXParodyHDDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(XXXParodyHDConstants.videoUrl(code))
            XXXParodyHDParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = xxxParodyHdStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        val chosen = sources.maxByOrNull { it.height } ?: sources.firstOrNull()
        rememberReferer(
            code,
            chosen?.referer?.takeIf { it.isNotBlank() } ?: parsed.pageUrl,
        )
        parsed.copy(sources = sources)
    }

    fun rememberReferer(code: String, referer: String) {
        if (referer.isNotBlank()) xxxParodyHdNetwork.get().rememberStreamReferer(code, referer)
    }

    private suspend fun postRest(path: String, json: String): String = withContext(Dispatchers.IO) {
        val body = json.toRequestBody("application/json".toMediaType())
        val response = xxxParodyHdNetwork.get().service.postJson("${restBase}$path", body)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun vote(postId: String, choice: String): Result<XXXParodyHDVote> = runCatching {
        val obj = org.json.JSONObject(postRest("vote/$postId", """{"v":"$choice"}"""))
        if (!obj.optBoolean("ok")) throw IOException("Vote rejected")
        XXXParodyHDVote(
            up = obj.optInt("up"),
            down = obj.optInt("down"),
            pct = obj.optInt("pct"),
        )
    }

    suspend fun registerView(postId: String): Result<String> = runCatching {
        if (!viewed.add(postId)) return@runCatching ""
        val obj = org.json.JSONObject(postRest("view/$postId", "{}"))
        obj.opt("v")?.toString().orEmpty()
    }

    companion object {
        private val restBase: String
            get() = "${XXXParodyHDConstants.BASE_URL}/wp-json/spt/v1/"
        private val viewed = ConcurrentHashMap.newKeySet<String>()

        fun instance(): XXXParodyHDRepo =
            SiteObjectsEntryPoint.get(applicationContext).xxxParodyHdRepo()
    }
}
