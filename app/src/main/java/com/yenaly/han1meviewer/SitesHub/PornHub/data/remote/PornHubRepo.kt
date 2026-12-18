package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.MissAV.ui.video.SubtitleCue
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubCategory
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubComment
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubDetail
import com.yenaly.han1meviewer.SitesHub.PornHub.data.model.PornHubListPage
import com.yenaly.han1meviewer.SitesHub.PornHub.data.parser.PornHubParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import java.io.IOException
import dagger.Lazy

@Singleton
class PornHubRepo @Inject constructor(
    private val pornHubNetwork: Lazy<PornHubNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val network = pornHubNetwork.get()
        network.ensureCookies()
        val response = network.service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<PornHubListPage> = runCatching {
        val html = fetchHtml(url)
        withContext(Dispatchers.Default) { PornHubParser.parseListPage(html, url) }
    }

    suspend fun detail(code: String): Result<PornHubDetail> = runCatching {
        val pageUrl = PornHubConstants.videoUrl(code)
        val html = fetchHtml(pageUrl)
        val parsed = withContext(Dispatchers.Default) {
            PornHubParser.parseDetail(html, code) ?: throw IOException("Could not read video page")
        }
        val withRemote = if (parsed.remoteMediaUrls.isEmpty()) parsed else {
            val referer = PornHubConstants.BASE_URL + "/"
            val extra = parsed.remoteMediaUrls.flatMap { fetchRemoteSources(it, pageUrl, referer) }
            parsed.copy(sources = PornHubParser.mergeSources(parsed.sources + extra))
        }
        pornHubNetwork.get().rememberStreamReferer(code, PornHubConstants.BASE_URL + "/")
        withRemote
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
                val network = pornHubNetwork.get()
                network.ensureCookies()
                val response = network.service.getWithHeaders(
                    url,
                    mapOf("Referer" to detail.pageUrl, "X-Requested-With" to "XMLHttpRequest"),
                )
                if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
                response.body()?.string().orEmpty()
            }
            withContext(Dispatchers.Default) { PornHubParser.parseCommentsHtml(body) }
        }

    /** Official captions, when the video has them. */
    suspend fun captions(detail: PornHubDetail): Result<List<SubtitleCue>> = runCatching {
        if (detail.captionsUrl.isBlank()) return@runCatching emptyList()
        val raw = withContext(Dispatchers.IO) {
            val network = pornHubNetwork.get()
            network.ensureCookies()
            val response = network.service.getWithHeaders(detail.captionsUrl, mapOf("Referer" to detail.pageUrl))
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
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
            val response = pornHubNetwork.get().service.getWithHeaders(
                mediaUrl,
                mapOf(
                    "Referer" to pageUrl,
                    "Accept" to "application/json, text/javascript, */*; q=0.01",
                    "X-Requested-With" to "XMLHttpRequest",
                ),
            )
            if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
            val body = response.body()?.string().orEmpty()
            val array = Json.parseToJsonElement(body) as? JsonArray ?: throw IOException("Bad media list")
            PornHubParser.parseDefinitions(array, referer).sources
        }
    }.getOrDefault(emptyList())

    companion object {
        fun instance(): PornHubRepo = SiteObjectsEntryPoint.get(applicationContext).pornHubRepo()
    }
}
