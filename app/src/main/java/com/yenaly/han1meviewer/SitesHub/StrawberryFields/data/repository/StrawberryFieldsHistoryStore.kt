package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository

import com.yenaly.han1meviewer.sites.BaseSiteHistoryStore
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsHistoryDao
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.local.StrawberryFieldsHistoryEntity
import com.yenaly.han1meviewer.sites.SiteHistoryRow
import dagger.Lazy
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StrawberryFieldsHistoryStore @Inject constructor(
    private val repo: Lazy<StrawberryFieldsHistoryRepo>,
    private val dao: Lazy<StrawberryFieldsHistoryDao>,
) : BaseSiteHistoryStore<StrawberryFieldsHistoryEntity>(StrawberryFieldsHistoryEntity.serializer()) {

    override fun entries() = repo.get().loadAll()

    override suspend fun page(limit: Int) = dao.get().getPage(limit, 0)

    override suspend fun all() = dao.get().getAllHistorySync()

    override suspend fun replaceAll(list: List<StrawberryFieldsHistoryEntity>) {
        dao.get().deleteAll()
        dao.get().insertAll(list)
    }

    override fun row(item: StrawberryFieldsHistoryEntity) = with(item) {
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
