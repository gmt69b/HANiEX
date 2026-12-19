package com.yenaly.han1meviewer.logic

import com.yenaly.han1meviewer.util.logId

import android.util.Log
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SiteType
import android.content.Context
import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDao
import com.yenaly.han1meviewer.logic.dao.DownloadGroupDao
import com.yenaly.han1meviewer.logic.dao.HKeyframeDao
import com.yenaly.han1meviewer.logic.dao.HanimeAdvancedSearchHistoryDao
import com.yenaly.han1meviewer.logic.dao.SearchHistoryDao
import com.yenaly.han1meviewer.logic.dao.SideDishDao
import com.yenaly.han1meviewer.logic.dao.WatchHistoryDao
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.logic.entity.HKeyframeHeader
import com.yenaly.han1meviewer.logic.entity.HKeyframeType
import com.yenaly.han1meviewer.logic.entity.HanimeAdvancedSearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.SearchOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import com.yenaly.han1meviewer.util.applicationContext
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton

private const val SITE_GROUP_ID_PREFIX = "download_site_group_id_"
private const val SITE_GROUPS_MIGRATED = "download_site_groups_migrated_v1"

fun Set<SearchOption>.toDbString(): String =
    mapNotNull { it.searchKey }.joinToString(",")

fun String.toSearchOptionSet(): Set<SearchOption> =
    if (isBlank()) emptySet()
    else split(",").map { SearchOption(searchKey = it) }.toSet()

@Singleton
class DatabaseRepo @Inject constructor(
    @ApplicationContext context: Context,
    preferences: Preferences,
    hKeyframeDao: HKeyframeDao,
    searchHistoryDao: SearchHistoryDao,
    advancedSearchDao: HanimeAdvancedSearchHistoryDao,
    watchHistoryDao: WatchHistoryDao,
    hanimeDownloadDao: HanimeDownloadDao,
    downloadGroupDao: DownloadGroupDao,
    checkInRecordDao: CheckInRecordDao,
    sideDishDao: SideDishDao,
) {

    val hKeyframe = HKeyframeRepo(context, preferences, hKeyframeDao)
    val searchHistory = SearchHistoryRepo(searchHistoryDao)
    val advancedSearch = AdvancedSearchRepo(advancedSearchDao)
    val watchHistory = WatchHistoryRepo(watchHistoryDao)
    val hanimeDownload = HanimeDownloadRepo(
        preferences, hanimeDownloadDao, downloadGroupDao,
    )
    val checkInRecord = CheckInRecordRepo(checkInRecordDao, sideDishDao)

    class HKeyframeRepo(
        private val context: Context,
        private val preferences: Preferences,
        private val hKeyframeDao: HKeyframeDao,
    ) {
        fun loadAll(keyword: String? = null) =
            if (keyword != null) hKeyframeDao.loadAll(keyword)
            else hKeyframeDao.loadAll()

        @OptIn(ExperimentalSerializationApi::class)
        fun loadAllShared(): Flow<List<HKeyframeType>> = flow {
            val res = context.assets.let { assets ->
                assets.list("h_keyframes")?.asSequence()
                    ?.filter { it.endsWith(".json") }
                    ?.mapNotNull { fileName ->
                        try {
                            assets.open("h_keyframes/$fileName").use { inputStream ->
                                Json.decodeFromStream<HKeyframeEntity>(inputStream)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            null
                        }
                    }
                    ?.sortedWith(
                        compareBy<HKeyframeEntity> { it.group }.thenBy { it.episode }
                    )
                    ?.groupBy { it.group ?: "???" }
                    ?.flatMap { (group, entities) ->
                        listOf(HKeyframeHeader(title = group, attached = entities)) + entities
                    }
                    .orEmpty()
            }
            emit(res)
        }

        suspend fun findBy(videoCode: String) =
            hKeyframeDao.findBy(videoCode)

        @OptIn(ExperimentalSerializationApi::class)
        fun observe(videoCode: String): Flow<HKeyframeEntity?> {
            if (preferences.sharedHKeyframesEnable) {
                return flow t@{
                    val find = hKeyframeDao.findBy(videoCode)
                    if (find == null || preferences.sharedHKeyframesUseFirst) {
                        runCatching {
                            context.assets
                                .open("h_keyframes/$videoCode.json")
                                .use { inputStream ->
                                    val entity = Json.decodeFromStream<HKeyframeEntity>(inputStream)
                                    this@t.emit(entity)
                                }
                        }.onFailure { e ->

                            if (e is FileNotFoundException) {
                                Log.w("HKeyframe", "未找到关键帧文件: ${videoCode.logId()}.json")
                            } else {
                                Log.e("HKeyframe", "读取关键帧失败: ${e.message}", e)
                            }
                        }
                    } else {
                        hKeyframeDao.observe(videoCode).collect {
                            this@t.emit(it)
                        }
                    }
                }.catch t@{ e ->
                    e.printStackTrace()
                    hKeyframeDao.observe(videoCode).collect {
                        this@t.emit(it)
                    }
                }
            }
            return hKeyframeDao.observe(videoCode)
        }

        suspend fun insert(entity: HKeyframeEntity) = hKeyframeDao.insert(entity)

        suspend fun update(entity: HKeyframeEntity) = hKeyframeDao.update(entity)

        suspend fun delete(entity: HKeyframeEntity) =
            hKeyframeDao.delete(entity)

        suspend fun getAll() = hKeyframeDao.getAll()

        suspend fun modifyKeyframe(
            videoCode: String,
            oldKeyframe: HKeyframeEntity.Keyframe, keyframe: HKeyframeEntity.Keyframe,
        ) = hKeyframeDao.modifyKeyframe(videoCode, oldKeyframe, keyframe)

        suspend fun appendKeyframe(
            videoCode: String, title: String,
            keyframe: HKeyframeEntity.Keyframe,
        ) = hKeyframeDao.appendKeyframe(videoCode, title, keyframe)

        suspend fun removeKeyframe(
            videoCode: String,
            keyframe: HKeyframeEntity.Keyframe,
        ) = hKeyframeDao.removeKeyframe(videoCode, keyframe)

    }

    class SearchHistoryRepo(
        private val searchHistoryDao: SearchHistoryDao,
    ) {
        @JvmOverloads
        fun loadAll(keyword: String? = null) =
            if (keyword.isNullOrBlank()) searchHistoryDao.loadAll()
            else searchHistoryDao.loadAll(keyword)

        suspend fun delete(history: SearchHistoryEntity) =
            searchHistoryDao.delete(history)

        suspend fun insert(history: SearchHistoryEntity) =
            searchHistoryDao.insertOrUpdate(history)

        suspend fun deleteByKeyword(query: String) =
            searchHistoryDao.deleteByKeyword(query)

        suspend fun getAllOnce() = searchHistoryDao.loadAllOnce()

    }

    class AdvancedSearchRepo(
        private val dao: HanimeAdvancedSearchHistoryDao,
    ) {
        suspend fun saveSearch(
            query: String?,
            genre: String?,
            sort: String?,
            broad: Boolean?,
            date: String?,
            duration: String?,
            tags: Set<SearchOption>?,
            brands: Set<SearchOption>?
        ) {
            val entity = HanimeAdvancedSearchHistoryEntity(
                query = query,
                genre = genre,
                sort = sort,
                broad = broad,
                date = date,
                duration = duration,
                tags = tags?.toDbString(),
                brands = brands?.toDbString()
            )
            dao.insertHistory(entity)
        }

        fun getSearchHistories(limit: Int = 20) = dao.loadHistories(limit)
        suspend fun deleteHistory(id: Long) = dao.deleteHistory(id)

        suspend fun getAllOnce() = dao.getAllOnce()

    }

    class WatchHistoryRepo(
        private val watchHistoryDao: WatchHistoryDao,
    ) {
        fun loadAll() =
            watchHistoryDao.loadAll()

        suspend fun delete(history: WatchHistoryEntity) =
            watchHistoryDao.delete(history)

        suspend fun deleteAll() =
            watchHistoryDao.deleteAll()

        suspend fun update(history: WatchHistoryEntity) =
            watchHistoryDao.update(history)

        suspend fun updateProgress(videoCode: String,progress: Long) =
            watchHistoryDao.updateProgress(videoCode, progress)

        suspend fun insert(history: WatchHistoryEntity) =
            watchHistoryDao.insertOrUpdate(history)

        suspend fun findBy(videoCode: String) =
            watchHistoryDao.findBy(videoCode)

        suspend fun getWatched(resultList: List<String>) =
            watchHistoryDao.getWatchedCodes(resultList)

        suspend fun markWatched(videoCode: String) =
            watchHistoryDao.markWatched(videoCode)

        suspend fun getAll() = watchHistoryDao.getAll()

        suspend fun updateCoverUrl(videoCode: String, coverUrl: String) =
            watchHistoryDao.updateCoverUrl(videoCode, coverUrl)

        suspend fun getRecentWatches(limit: Int) =
            watchHistoryDao.getRecentWatches(limit)

        suspend fun findByVideoCodes(videoCodes: List<String>) =
            watchHistoryDao.findByVideoCodes(videoCodes)

    }

    class CheckInRecordRepo(
        private val checkInDao: CheckInRecordDao,
        private val sideDishDao: SideDishDao,
    ) {
        suspend fun getAllRecords(): List<CheckInRecordEntity> = checkInDao.getAllRecords()
        suspend fun getAllSideDishes() = sideDishDao.getAll()
        suspend fun updateSideDishCoverUrl(videoCode: String, coverUrl: String) =
            sideDishDao.updateCoverUrl(videoCode, coverUrl)
        suspend fun findSideDishesByVideoCodes(videoCodes: List<String>) =
            sideDishDao.findByVideoCodes(videoCodes)
    }

    class HanimeDownloadRepo(
        private val preferences: Preferences,
        private val hanimeDownloadDao: HanimeDownloadDao,
        private val downloadGroupDao: DownloadGroupDao,
    ) {
        fun loadAllDownloadingHanime() =
            hanimeDownloadDao.loadAllDownloadingHanime()

        suspend fun loadAllDownloadingHanimeOnce() =
            hanimeDownloadDao.loadAllDownloadingHanimeOnce()

        fun loadAllDownloadedHanime(
            sortedBy: HanimeDownloadEntity.SortedBy,
            ascending: Boolean,
        ) = when (sortedBy) {
            HanimeDownloadEntity.SortedBy.TITLE ->
                hanimeDownloadDao.loadAllDownloadedHanimeByTitle(ascending)

            HanimeDownloadEntity.SortedBy.ID ->
                hanimeDownloadDao.loadAllDownloadedHanimeById(ascending)
        }
        suspend fun delete(videoCode: String, quality: String) =
            hanimeDownloadDao.delete(videoCode, quality)

        suspend fun delete(videoCode: String) =
            hanimeDownloadDao.delete(videoCode)

        suspend fun pauseAll() =
            hanimeDownloadDao.pauseAll()

        suspend fun delete(entity: HanimeDownloadEntity) =
            hanimeDownloadDao.delete(entity)

        suspend fun insert(entity: HanimeDownloadEntity) =
            hanimeDownloadDao.insert(entity)

        suspend fun update(entity: HanimeDownloadEntity) =
            hanimeDownloadDao.update(entity)

        suspend fun updateKeepingGroup(entity: HanimeDownloadEntity) =
            hanimeDownloadDao.updateKeepingGroup(entity)

        suspend fun updateVideoUri(id: Int, videoUri: String) =
            hanimeDownloadDao.updateVideoUri(id, videoUri)

        suspend fun updateCoverUri(id: Int, coverUri: String?) =
            hanimeDownloadDao.updateCoverUri(id, coverUri)

        suspend fun getAll() = hanimeDownloadDao.getAll()

        suspend fun updateCoverUrl(videoCode: String, coverUrl: String) =
            hanimeDownloadDao.updateCoverUrl(videoCode, coverUrl)

        suspend fun updateProgress(id: Int, downloaded: Long, length: Long) =
            hanimeDownloadDao.updateProgress(id, downloaded, length)

        suspend fun updateDownloadedLength(id: Int, downloaded: Long) =
            hanimeDownloadDao.updateDownloadedLength(id, downloaded)

        suspend fun markDownloading(videoCode: String) =
            hanimeDownloadDao.markDownloading(videoCode)

        suspend fun markQueued(videoCode: String) =
            hanimeDownloadDao.markQueued(videoCode)

        suspend fun markPaused(videoCode: String) =
            hanimeDownloadDao.markPaused(videoCode)

        suspend fun find(videoCode: String, quality: String) =
            hanimeDownloadDao.find(videoCode, quality)

        suspend fun find(videoCode: String) =
            hanimeDownloadDao.find(videoCode)

        suspend fun updateCoverUri(videoCode: String, quality: String, coverUri: String) =
            hanimeDownloadDao.updateCoverUri(videoCode, quality, coverUri)

        suspend fun insertDefaultGroup() =
            downloadGroupDao.insertDefaultGroup()

        fun getAllGroups()=
            downloadGroupDao.getAllGroups()

        suspend fun getGroupById(id: Int)=
            downloadGroupDao.getGroupById(id)

        suspend fun findGroupByName(name: String)=
            downloadGroupDao.getGroupByName(name)

        suspend fun updateVideoGroup(videoCode: String, newGroupId: Int)=
            hanimeDownloadDao.updateVideoGroup(videoCode, newGroupId)

        suspend fun findGroupIdOfSeries(videoCodes: List<String>) =
            hanimeDownloadDao.findGroupIdOfSeries(videoCodes)

        suspend fun createNewGroup(name: String): Long{
            val maxIndex = downloadGroupDao.getMaxOrderIndex() ?: 0
            val newIndex = maxIndex + 1
            val newGroup = DownloadGroupEntity(
                name = name,
                orderIndex = newIndex
            )
            return downloadGroupDao.insert(newGroup)
        }
        suspend fun deleteGroup(group: DownloadGroupEntity) {
            downloadGroupDao.deleteGroup(group)
        }

        suspend fun updateGroup(group: DownloadGroupEntity)=
            downloadGroupDao.update(group)

        private val siteGroupMutex = Mutex()

        fun siteGroupName(site: SiteType): String = when (site) {
            SiteType.HANIME, SiteType.JAVCHU -> "Hanime1"
            else -> com.yenaly.han1meviewer.sites.SiteRegistry.downloadGroupName(site)
        }

        fun siteOfVideoCode(videoCode: String): SiteType =
            SiteCheckIn.siteOfDishCode(videoCode) ?: SiteType.HANIME

        suspend fun siteGroupId(site: SiteType): Int = siteGroupMutex.withLock {
            val key = SITE_GROUP_ID_PREFIX + (if (site == SiteType.JAVCHU) SiteType.HANIME else site).name
            val sp = preferences.preferenceSp
            val saved = sp.getInt(key, -1)
            if (saved > 0 && downloadGroupDao.getGroupById(saved) != null) return@withLock saved
            val name = siteGroupName(site)
            val id = downloadGroupDao.getGroupByName(name)?.id ?: createNewGroup(name).toInt()
            sp.edit().putInt(key, id).apply()
            id
        }

        suspend fun groupIdForVideoCode(videoCode: String): Int =
            siteGroupId(siteOfVideoCode(videoCode))

        suspend fun migrateToSiteGroupsOnce() {
            val sp = preferences.preferenceSp
            if (sp.getBoolean(SITE_GROUPS_MIGRATED, false)) return
            downloadGroupDao.insertDefaultGroup()
            SiteType.entries.filter { it != SiteType.JAVCHU }.forEach { siteGroupId(it) }
            hanimeDownloadDao.getAll()
                .filter { it.groupId == DownloadGroupEntity.DEFAULT_GROUP_ID }
                .map { it.videoCode }
                .distinct()
                .forEach { code ->
                    hanimeDownloadDao.updateVideoGroup(code, groupIdForVideoCode(code))
                }
            sp.edit().putBoolean(SITE_GROUPS_MIGRATED, true).apply()
        }

    }

    companion object {
        fun get(): DatabaseRepo = ServicesEntryPoint.get(applicationContext).databaseRepo()

        val HKeyframe: HKeyframeRepo get() = get().hKeyframe
        val SearchHistory: SearchHistoryRepo get() = get().searchHistory
        val HanimeAdvancedSearchRepo: AdvancedSearchRepo get() = get().advancedSearch
        val WatchHistory: WatchHistoryRepo get() = get().watchHistory
        val HanimeDownload: HanimeDownloadRepo get() = get().hanimeDownload
        val CheckInRecord: CheckInRecordRepo get() = get().checkInRecord
    }
}
