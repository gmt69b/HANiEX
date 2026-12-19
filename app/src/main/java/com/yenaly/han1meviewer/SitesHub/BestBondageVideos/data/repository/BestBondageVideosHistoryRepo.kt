package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local.BestBondageVideosDatabase
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local.BestBondageVideosHistoryDao
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.local.BestBondageVideosHistoryEntity
@Singleton
class BestBondageVideosHistoryRepo @Inject constructor(
    private val dao: BestBondageVideosHistoryDao,
) {

    private val writeMutex = Mutex()

    suspend fun insertOrUpdate(history: BestBondageVideosHistoryEntity) {
        withContext(Dispatchers.IO) { dao.insertOrUpdate(history) }
    }

    suspend fun getAllHistory(): List<BestBondageVideosHistoryEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllHistorySync() }
            .onFailure { android.util.Log.e("BestBondageVideosHistoryRepo", "Error getting history", it) }
            .getOrDefault(emptyList())
    }

    fun loadAll(): Flow<List<BestBondageVideosHistoryEntity>> = dao.loadAll()

    suspend fun deleteAll() {
        withContext(Dispatchers.IO) { dao.deleteAll() }
    }

    suspend fun deleteByVideoCode(videoCode: String) {
        withContext(Dispatchers.IO) { dao.deleteByVideoCode(videoCode) }
    }

    suspend fun getByVideoCode(videoCode: String): BestBondageVideosHistoryEntity? =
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
                BestBondageVideosHistoryEntity(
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

    /**
     * Records that the video page was opened ("viewed") without touching playback progress.
     * A row that was already played keeps its position, durations and counters.
     */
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
                    ) ?: BestBondageVideosHistoryEntity(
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
