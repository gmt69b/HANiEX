package com.yenaly.han1meviewer.SitesHub.Balbums.data.repository

import com.yenaly.han1meviewer.sites.BaseSiteHistoryStore
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryDao
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryEntity
import com.yenaly.han1meviewer.sites.SiteHistoryRow
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BalbumsHistoryStore @Inject constructor(
    private val repo: Lazy<BalbumsHistoryRepo>,
    private val dao: Lazy<BalbumsHistoryDao>,
) : BaseSiteHistoryStore<BalbumsHistoryEntity>(BalbumsHistoryEntity.serializer()) {

    override fun entries() = repo.get().loadAll()

    override suspend fun page(limit: Int) = dao.get().getPage(limit, 0)

    override suspend fun all() = dao.get().getAllHistorySync()

    override suspend fun replaceAll(list: List<BalbumsHistoryEntity>) {
        dao.get().deleteAll()
        dao.get().insertAll(list)
    }

    override fun row(item: BalbumsHistoryEntity) = with(item) {
        SiteHistoryRow(
            videoCode = videoCode,
            title = title,
            coverUrl = coverUrl,
            watchDate = watchDate,
            lastPosition = 0L,
            totalDuration = 0L,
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
    ) = Unit
}
