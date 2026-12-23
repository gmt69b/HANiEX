package com.yenaly.han1meviewer.util.offline

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.download.DownloadSort
import com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.download.downloadSortComparator
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import dagger.Lazy

@Singleton
class DownloadedQueue @Inject constructor(
    private val hanimeDownloadDao: Lazy<HanimeDownloadDao>,
) {

    sealed interface Scope {
        data object All : Scope
        data class Group(val id: Int) : Scope
        data class Site(val site: SiteType) : Scope

        data class Codes(val codes: List<String>) : Scope
    }

    @Volatile
    var scope: Scope = Scope.All

    @Volatile
    var sort: DownloadSort = DownloadSort.DATE_DESC

    fun setContext(scope: Scope, sort: DownloadSort) {
        this.scope = scope
        this.sort = sort
    }

    fun siteOf(code: String): SiteType = SiteCheckIn.siteOfDishCode(code) ?: SiteType.HANIME

    suspend fun load(currentCode: String?): List<HanimeDownloadEntity> = withContext(Dispatchers.IO) {
        val all = runCatching {
            hanimeDownloadDao.get().getFinishedNewestFirst()
        }.getOrDefault(emptyList()).distinctBy { it.videoCode }
            // Extension videos play as plain local files, so they stay out of the site queue.
            .filterNot { com.yenaly.han1meviewer.util.DownloadLayout.isExtensionCode(it.videoCode) }
        val scoped = when (val s = scope) {
            Scope.All -> all
            is Scope.Group -> all.filter { it.groupId == s.id }
            is Scope.Site -> all.filter { siteOf(it.videoCode) == s.site }
            is Scope.Codes -> {
                val wanted = s.codes.toHashSet()
                all.filter { it.videoCode in wanted }
            }
        }
        val base = if (currentCode == null || scoped.any { it.videoCode == currentCode }) scoped else all
        base.map { VideoWithCategories(it, emptyList()) }
            .sortedWith(downloadSortComparator(sort))
            .map { it.video }
    }

    fun previousOf(list: List<HanimeDownloadEntity>, code: String): HanimeDownloadEntity? {
        val i = list.indexOfFirst { it.videoCode == code }
        return if (i > 0) list[i - 1] else null
    }

    fun nextOf(list: List<HanimeDownloadEntity>, code: String): HanimeDownloadEntity? {
        val i = list.indexOfFirst { it.videoCode == code }
        return if (i >= 0 && i < list.lastIndex) list[i + 1] else null
    }

    fun relatedWindow(
        list: List<HanimeDownloadEntity>,
        code: String,
        perSide: Int = 8,
        maxTotal: Int = 16,
    ): List<HanimeDownloadEntity> {
        val i = list.indexOfFirst { it.videoCode == code }
        if (i < 0) return list.take(maxTotal)
        var before = minOf(perSide, i)
        var after = minOf(perSide, list.lastIndex - i)
        if (before < perSide) after = minOf(list.lastIndex - i, maxTotal - before)
        if (after < perSide) before = minOf(i, maxTotal - after)
        return list.subList(i - before, i) + list.subList(i + 1, i + 1 + after)
    }

    companion object {
        fun instance(): DownloadedQueue = SiteObjectsEntryPoint.get(applicationContext).downloadedQueue()
    }
}
