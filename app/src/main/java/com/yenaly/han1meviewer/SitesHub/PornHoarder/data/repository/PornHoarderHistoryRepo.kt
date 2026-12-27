package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local.PornHoarderDatabase
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local.PornHoarderHistoryDao
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local.PornHoarderHistoryEntity

@Singleton
class PornHoarderHistoryRepo @Inject constructor(
    private val dao: PornHoarderHistoryDao,
) {

    private val writeMutex = Mutex()

    suspend fun insertOrUpdate(history: PornHoarderHistoryEntity) {
        withContext(Dispatchers.IO) { dao.insertOrUpdate(history) }
    }

    suspend fun getAllHistory(): List<PornHoarderHistoryEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllHistorySync() }
            .onFailure { android.util.Log.e("PornHoarderHistoryRepo", "Error getting history", it) }
            .getOrDefault(emptyList())
    }

    fun loadAll(): Flow<List<PornHoarderHistoryEntity>> = dao.loadAll()

    suspend fun deleteAll() {
        withContext(Dispatchers.IO) { dao.deleteAll() }
    }

    suspend fun deleteByVideoCode(videoCode: String) {
        withContext(Dispatchers.IO) { dao.deleteByVideoCode(videoCode) }
    }

    suspend fun getByVideoCode(videoCode: String): PornHoarderHistoryEntity? =
        withContext(Dispatchers.IO) {
            runCatching { dao.getByVideoCode(videoCode) }.getOrNull()
        }

    suspend fun upsertWatchProgress(
        videoCode: String,
        title: String,
        coverUrl: String,
        currentPosition: Long,
        totalDuration: Long,
        isPlaying: Boolean,
        wasPlayed: Boolean,
    ) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val existing = dao.getByVideoCode(videoCode)
            val now = System.currentTimeMillis()

            val history = if (existing != null) {
                val newWatchCount =
                    if (wasPlayed) existing.watchCount + 1 else existing.watchCount
                val newPlayCount =
                    if (wasPlayed && isPlaying) existing.playCount + 1 else existing.playCount
                val newWatchDuration = if (isPlaying) {
                    existing.watchDuration +
                            (currentPosition - existing.lastPosition).coerceAtLeast(0)
                } else existing.watchDuration

                existing.copy(
                    watchDate = now,
                    watchDuration = newWatchDuration,
                    lastPosition = currentPosition,
                    totalDuration = totalDuration,
                    watchCount = newWatchCount,
                    playCount = newPlayCount,
                    isPlayed = wasPlayed || existing.isPlayed,
                    lastPlayedDate = if (wasPlayed && isPlaying) now else existing.lastPlayedDate,
                )
            } else {
                PornHoarderHistoryEntity(
                    videoCode = videoCode,
                    title = title,
                    coverUrl = coverUrl,
                    watchDate = now,
                    watchDuration = 0,
                    lastPosition = currentPosition,
                    totalDuration = totalDuration,
                    watchCount = if (wasPlayed) 1 else 0,
                    playCount = if (wasPlayed && isPlaying) 1 else 0,
                    isPlayed = wasPlayed,
                    lastPlayedDate = if (wasPlayed && isPlaying) now else null,
                )
            }
            dao.insertOrUpdate(history)
        }
    }

    suspend fun recordView(videoCode: String, title: String, coverUrl: String) =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val existing = dao.getByVideoCode(videoCode)
                val now = System.currentTimeMillis()
                dao.insertOrUpdate(
                    existing?.copy(
                        title = title.ifBlank { existing.title },
                        coverUrl = coverUrl.ifBlank { existing.coverUrl },
                        watchDate = now,
                    ) ?: PornHoarderHistoryEntity(
                        videoCode = videoCode,
                        title = title,
                        coverUrl = coverUrl,
                        watchDate = now,
                        watchCount = 0,
                    )
                )
            }
        }
}
