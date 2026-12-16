package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionHosts
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionSettings
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionServer
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionSource
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionDetail
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.model.FuckingSessionListPage
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.parser.FuckingSessionParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class FuckingSessionRepo @Inject constructor(
    private val fuckingSessionNetwork: Lazy<FuckingSessionNetwork>,
    private val fuckingSessionStreamResolver: Lazy<FuckingSessionStreamResolver>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = fuckingSessionNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int): Result<FuckingSessionListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FuckingSessionParser.parseListPage(fetchHtml(FuckingSessionConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<FuckingSessionListPage> = runCatching {
        withContext(Dispatchers.Default) {
            FuckingSessionParser.parseListPage(fetchHtml(FuckingSessionConstants.searchUrl(query, page)))
        }
    }

    suspend fun detail(code: String): Result<FuckingSessionDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(FuckingSessionConstants.videoUrl(code))
            FuckingSessionParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        val servers = FuckingSessionHosts.ordered(parsed.servers, FuckingSessionSettings.preferredServer)
        var active: FuckingSessionServer? = null
        var sources = emptyList<FuckingSessionSource>()
        for (server in servers) {
            sources = sources(server, parsed.pageUrl)
            if (sources.isNotEmpty()) {
                active = server
                break
            }
        }
        sources.firstOrNull()?.let { rememberReferer(code, it.referer) }
        parsed.copy(servers = servers, activeServer = active, sources = sources)
    }

    suspend fun sources(server: FuckingSessionServer, pageUrl: String): List<FuckingSessionSource> =
        withContext(Dispatchers.IO) { fuckingSessionStreamResolver.get().resolve(server, pageUrl) }

    /** Downloads look the referer up by video code. */
    fun rememberReferer(code: String, referer: String) {
        if (referer.isNotBlank()) fuckingSessionNetwork.get().rememberStreamReferer(code, referer)
    }

    companion object {
        fun instance(): FuckingSessionRepo = SiteObjectsEntryPoint.get(applicationContext).fuckingSessionRepo()
    }
}
