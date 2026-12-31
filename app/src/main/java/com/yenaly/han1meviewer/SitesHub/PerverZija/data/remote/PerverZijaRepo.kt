package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaDetail
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaEntityPage
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaListPage
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.model.PerverZijaStream
import com.yenaly.han1meviewer.SitesHub.PerverZija.data.parser.PerverZijaParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

object PerverZijaRepo {

    private val RETRYABLE_CODES = setOf(408, 425, 429, 500, 502, 503, 504, 520, 521, 522, 523, 524)
    private const val MAX_ATTEMPTS = 3

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        var last: IOException = IOException("Request failed")
        for (attempt in 1..MAX_ATTEMPTS) {
            if (attempt > 1) delay(500L * (attempt - 1))
            try {
                val response = PerverZijaNetwork.get().service.get(url)
                if (response.isSuccessful) {
                    val body = response.body()?.string().orEmpty()
                    if (body.isNotBlank()) return@withContext body
                    last = IOException("Empty response")
                    continue
                }
                val code = response.code()
                response.errorBody()?.close()
                last = IOException("HTTP $code")
                if (code !in RETRYABLE_CODES) break
            } catch (e: IOException) {
                last = e
            }
        }
        throw last
    }

    /** The "See all" page first; if it has no readable videos, the home page carousel. */
    private suspend fun rail(path: String, dataId: String, page: Int): PerverZijaListPage {
        val own = try {
            fetchHtml(PerverZijaConstants.pagedUrl(path, page))
        } catch (e: IOException) {
            if (page > 1) throw e
            null
        }
        if (own != null) {
            val listed = PerverZijaParser.parseListPage(own)
            if (listed.items.isNotEmpty()) return listed
            val items = PerverZijaParser.parseRail(own, dataId)
            if (items.isNotEmpty()) return PerverZijaListPage(items, hasNext = false)
        }
        if (page > 1) return PerverZijaListPage(emptyList(), hasNext = false)
        val home = fetchHtml(PerverZijaConstants.pagedUrl("", 1))
        return PerverZijaListPage(PerverZijaParser.parseRail(home, dataId), hasNext = false)
    }

    suspend fun listing(path: String, page: Int): Result<PerverZijaListPage> = runCatching {
        withContext(Dispatchers.Default) {
            PerverZijaConstants.RAILS[path]?.let { return@withContext rail(path, it, page) }
            PerverZijaParser.parseListPage(fetchHtml(PerverZijaConstants.pagedUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<PerverZijaListPage> = runCatching {
        withContext(Dispatchers.Default) {
            PerverZijaParser.parseListPage(fetchHtml(PerverZijaConstants.searchUrl(query, page)))
        }
    }

    suspend fun entities(
        kind: PerverZijaConstants.EntityKind,
        page: Int,
    ): Result<PerverZijaEntityPage> = runCatching {
        withContext(Dispatchers.Default) {
            val html = fetchHtml(PerverZijaConstants.pagedUrl(kind.path, page))
            PerverZijaParser.parseEntities(html, kind)
        }
    }

    suspend fun streams(detail: PerverZijaDetail): List<PerverZijaStream> {
        if (detail.playerUrl.isBlank()) return emptyList()
        return PerverZijaStreamResolver.instance().resolve(detail.playerUrl)
    }

    suspend fun detail(code: String): Result<PerverZijaDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val url = PerverZijaConstants.videoUrl(code)
            PerverZijaParser.parseDetail(fetchHtml(url), code)
                ?: PerverZijaParser.parseDetail(fetchHtml(url), code)
                ?: throw IOException("Could not read video page")
        }
    }
}
