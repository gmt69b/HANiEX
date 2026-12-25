package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyDetail
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyEntityPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.model.PimpBunnyListPage
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.parser.PimpBunnyParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import dagger.Lazy

@Singleton
class PimpBunnyRepo @Inject constructor(
    private val pimpBunnyNetwork: Lazy<PimpBunnyNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = pimpBunnyNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun videos(url: String): Result<PimpBunnyListPage> = runCatching {
        withContext(Dispatchers.Default) { PimpBunnyParser.parseListPage(fetchHtml(url)) }
    }

    suspend fun entities(url: String, kind: PimpBunnyConstants.EntityKind): Result<PimpBunnyEntityPage> =
        runCatching {
            withContext(Dispatchers.Default) { PimpBunnyParser.parseEntityPage(fetchHtml(url), kind) }
        }

    suspend fun detail(code: String): Result<PimpBunnyDetail> = runCatching {
        val parsed = withContext(Dispatchers.Default) {
            val html = fetchHtml(PimpBunnyConstants.videoUrl(code))
            PimpBunnyParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
        parsed.sources.firstOrNull()?.referer?.takeIf { it.isNotBlank() }?.let {
            pimpBunnyNetwork.get().rememberStreamReferer(code, it)
        }
        parsed
    }

    companion object {
        fun instance(): PimpBunnyRepo = SiteObjectsEntryPoint.get(applicationContext).pimpBunnyRepo()
    }
}
