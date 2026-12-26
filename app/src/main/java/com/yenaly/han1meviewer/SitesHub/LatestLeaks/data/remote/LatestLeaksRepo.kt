package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksDetail
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.model.LatestLeaksListPage
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.parser.LatestLeaksParser
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LatestLeaksRepo @Inject constructor(
    private val latestLeaksNetwork: Lazy<LatestLeaksNetwork>,
    private val latestLeaksStreamResolver: Lazy<LatestLeaksStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = latestLeaksNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<LatestLeaksListPage> = runCatching {
        withContext(Dispatchers.Default) {
            LatestLeaksParser.parseListPage(
                fetchHtml(LatestLeaksConstants.pagedUrl(path, page))
            )
        }
    }

    suspend fun search(query: String, page: Int): Result<LatestLeaksListPage> = runCatching {
        withContext(Dispatchers.Default) {
            LatestLeaksParser.parseListPage(
                fetchHtml(LatestLeaksConstants.searchUrl(query, page))
            )
        }
    }

    suspend fun detail(code: String): Result<LatestLeaksDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(LatestLeaksConstants.videoUrl(code))
            LatestLeaksParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val sources = latestLeaksStreamResolver.get().resolve(parsed.embeds, parsed.pageUrl)
        val chosen = sources.maxByOrNull { it.height } ?: sources.firstOrNull()
        rememberReferer(
            code,
            chosen?.referer?.takeIf { it.isNotBlank() } ?: parsed.pageUrl,
        )
        parsed.copy(sources = sources)
    }

    fun rememberReferer(code: String, referer: String) {
        if (referer.isNotBlank()) latestLeaksNetwork.get().rememberStreamReferer(code, referer)
    }

    companion object {
        fun instance(): LatestLeaksRepo =
            SiteObjectsEntryPoint.get(applicationContext).latestLeaksRepo()
    }
}
