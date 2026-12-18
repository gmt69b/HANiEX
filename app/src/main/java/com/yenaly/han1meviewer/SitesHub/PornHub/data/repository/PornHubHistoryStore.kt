package com.yenaly.han1meviewer.SitesHub.PornHub.data.repository

import com.yenaly.han1meviewer.SitesHub.PornHub.data.local.PornHubHistoryDao
import com.yenaly.han1meviewer.SitesHub.PornHub.data.local.PornHubHistoryEntity
import com.yenaly.han1meviewer.sites.SiteHistoryRow
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Singleton
class PornHubHistoryStore @Inject constructor(
    private val repo: Lazy<PornHubHistoryRepo>,
    private val dao: Lazy<PornHubHistoryDao>,
) : SiteHistoryStore {

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(PornHubHistoryEntity.serializer())

    override fun observe(): Flow<List<SiteHistoryRow>> =
        repo.get().loadAll().map { list -> list.map { it.toRow() } }

    override suspend fun recent(limit: Int): List<SiteHistoryRow> =
        withContext(Dispatchers.IO) { dao.get().getPage(limit, 0).map { it.toRow() } }

    override suspend fun delete(videoCode: String) = repo.get().deleteByVideoCode(videoCode)

    override suspend fun deleteAll() = repo.get().deleteAll()

    override suspend fun saveProgress(
        videoCode: String,
        title: String,
        coverUrl: String,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
        completed: Boolean,
    ) {
        repo.get().upsertWatchProgress(
            videoCode, title, coverUrl, positionMs, durationMs, isPlaying, completed,
        )
    }

    override suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(listSerializer, dao.get().getAllHistorySync())
    }

    override suspend fun importJson(json: String) {
        val list = this.json.decodeFromString(listSerializer, json)
        withContext(Dispatchers.IO) {
            dao.get().deleteAll()
            dao.get().insertAll(list)
        }
    }

    private fun PornHubHistoryEntity.toRow() = SiteHistoryRow(
        videoCode = videoCode,
        title = title,
        coverUrl = coverUrl,
        watchDate = watchDate,
        lastPosition = lastPosition,
        totalDuration = totalDuration,
    )
}
