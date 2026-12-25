package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnDetail
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.model.SxyprnListPage
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.parser.SxyprnParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class SxyprnRepo @Inject constructor(
    private val sxyprnNetwork: Lazy<SxyprnNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = sxyprnNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<SxyprnListPage> = runCatching {
        withContext(Dispatchers.Default) {
            val items = SxyprnParser.parseListPage(fetchHtml(url))
            SxyprnListPage(items, SxyprnConstants.nextPageUrl(url).takeIf { items.isNotEmpty() })
        }
    }

    suspend fun detail(code: String): Result<SxyprnDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(SxyprnConstants.videoUrl(code))
            SxyprnParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            sxyprnNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    companion object {
        fun instance(): SxyprnRepo = SiteObjectsEntryPoint.get(applicationContext).sxyprnRepo()
    }
}
