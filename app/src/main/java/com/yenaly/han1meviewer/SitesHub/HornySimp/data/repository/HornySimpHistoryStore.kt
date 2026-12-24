package com.yenaly.han1meviewer.SitesHub.HornySimp.data.repository

import com.yenaly.han1meviewer.sites.BaseSiteHistoryStore
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpHistoryDao
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.local.HornySimpHistoryEntity
import com.yenaly.han1meviewer.sites.SiteHistoryRow
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HornySimpHistoryStore @Inject constructor(
    private val repo: Lazy<HornySimpHistoryRepo>,
    private val dao: Lazy<HornySimpHistoryDao>,
) : BaseSiteHistoryStore<HornySimpHistoryEntity>(HornySimpHistoryEntity.serializer()) {

    override fun entries() = repo.get().loadAll()

    override suspend fun page(limit: Int) = dao.get().getPage(limit, 0)

    override suspend fun all() = dao.get().getAllHistorySync()

    override suspend fun replaceAll(list: List<HornySimpHistoryEntity>) {
        dao.get().deleteAll()
        dao.get().insertAll(list)
    }

    override fun row(item: HornySimpHistoryEntity) = with(item) {
        SiteHistoryRow(
            videoCode = videoCode,
            title = title,
            coverUrl = coverUrl,
            watchDate = watchDate,
            lastPosition = lastPosition,
            totalDuration = totalDuration,
        )
    }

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
}
