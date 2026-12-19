package com.yenaly.han1meviewer.logic.dao.download

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Update
import com.yenaly.han1meviewer.logic.entity.download.DownloadGroupEntity
import com.yenaly.han1meviewer.logic.entity.download.FinishedDownloadRef
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.state.DownloadState
import kotlinx.coroutines.flow.Flow

@Dao
@TypeConverters(HanimeDownloadEntity.StateTypeConverter::class)
abstract class HanimeDownloadDao {

    @Query("SELECT * FROM HanimeDownloadEntity WHERE state != ${DownloadState.Mask.FINISHED} ORDER BY id DESC")
    abstract fun loadAllDownloadingHanime(): Flow<MutableList<HanimeDownloadEntity>>

    @Query("SELECT * FROM HanimeDownloadEntity ORDER BY id ASC")
    abstract suspend fun getAll(): List<HanimeDownloadEntity>

    @Query("SELECT videoCode FROM HanimeDownloadEntity WHERE state = ${DownloadState.Mask.FINISHED}")
    abstract fun loadFinishedCodes(): Flow<List<String>>

    @Query("SELECT videoCode, videoUri, coverUri FROM HanimeDownloadEntity WHERE state = ${DownloadState.Mask.FINISHED}")
    abstract fun loadFinishedRefs(): Flow<List<FinishedDownloadRef>>

    @Query("SELECT * FROM HanimeDownloadEntity WHERE state = ${DownloadState.Mask.FINISHED} ORDER BY id DESC")
    abstract suspend fun getFinishedNewestFirst(): List<HanimeDownloadEntity>

    @Query("SELECT * FROM HanimeDownloadEntity WHERE state != ${DownloadState.Mask.FINISHED} ORDER BY id DESC")
    abstract suspend fun loadAllDownloadingHanimeOnce(): MutableList<HanimeDownloadEntity>

    @Query("SELECT * FROM HanimeDownloadEntity WHERE state != ${DownloadState.Mask.FINISHED} ORDER BY id DESC LIMIT :limit")
    abstract suspend fun loadDownloadingHanimeOnce(limit: Int): MutableList<HanimeDownloadEntity>

    @Query(
        "SELECT * FROM HanimeDownloadEntity WHERE state = ${DownloadState.Mask.FINISHED} ORDER BY " +
                "CASE WHEN :ascending THEN title END ASC, CASE WHEN NOT :ascending THEN title END DESC"
    )
    @Transaction
    abstract fun loadAllDownloadedHanimeByTitle(ascending: Boolean): Flow<MutableList<VideoWithCategories>>

    @Query(
        "SELECT * FROM HanimeDownloadEntity WHERE state = ${DownloadState.Mask.FINISHED} ORDER BY " +
                "CASE WHEN :ascending THEN id END ASC, CASE WHEN NOT :ascending THEN id END DESC"
    )
    @Transaction
    abstract fun loadAllDownloadedHanimeById(ascending: Boolean): Flow<MutableList<VideoWithCategories>>

    @Query("DELETE FROM HanimeDownloadEntity WHERE (`videoCode` = :videoCode AND `quality` = :quality)")

    abstract suspend fun delete(videoCode: String, quality: String)

    @Query("DELETE FROM HanimeDownloadEntity WHERE (`videoCode` = :videoCode)")
    abstract suspend fun delete(videoCode: String)

    @Query(
        "UPDATE HanimeDownloadEntity SET `state` = ${DownloadState.Mask.PAUSED} WHERE state IN " +
                "(${DownloadState.Mask.UNKNOWN}, ${DownloadState.Mask.QUEUED}, ${DownloadState.Mask.DOWNLOADING})"
    )
    abstract suspend fun pauseAll()

    @Delete
    abstract suspend fun delete(entity: HanimeDownloadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(entity: HanimeDownloadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(entities: List<HanimeDownloadEntity>)

    @Query("DELETE FROM HanimeDownloadEntity")
    abstract suspend fun deleteAll()

    @Update(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun update(entity: HanimeDownloadEntity): Int

    @Query("SELECT * FROM HanimeDownloadEntity WHERE (`videoCode` = :videoCode AND `quality` = :quality) LIMIT 1")
    abstract suspend fun find(videoCode: String, quality: String): HanimeDownloadEntity?

    @Query("SELECT * FROM HanimeDownloadEntity WHERE (`videoCode` = :videoCode) LIMIT 1")
    abstract suspend fun find(videoCode: String): HanimeDownloadEntity?

    @Query("SELECT COUNT(*) FROM HanimeDownloadEntity WHERE (`videoCode` = :videoCode)")

    abstract suspend fun countBy(videoCode: String): Int

    @Query("UPDATE HanimeDownloadEntity SET groupId = :newGroupId WHERE videoCode = :videoCode")
    abstract suspend fun updateVideoGroup(videoCode: String, newGroupId: Int)

    @Query("SELECT groupId FROM HanimeDownloadEntity WHERE id = :id")
    abstract suspend fun findGroupId(id: Int): Int?

    @Query("SELECT state FROM HanimeDownloadEntity WHERE id = :id")
    abstract suspend fun findState(id: Int): Int?

    /**
     * Only updates the local video URI. The real document URI is stored and used for resume /
     * playback, the file name is never rebuilt from the title again.
     */
    @Query("UPDATE HanimeDownloadEntity SET videoUri = :videoUri WHERE id = :id")
    abstract suspend fun updateVideoUri(id: Int, videoUri: String): Int

    @Query("UPDATE HanimeDownloadEntity SET coverUri = :coverUri WHERE id = :id")
    abstract suspend fun updateCoverUri(id: Int, coverUri: String?)

    @Query(
        "UPDATE HanimeDownloadEntity SET `downloadedLength` = :downloaded, `length` = :length, " +
                "`state` = ${DownloadState.Mask.DOWNLOADING} WHERE `id` = :id AND `state` IN " +
                "(${DownloadState.Mask.UNKNOWN}, ${DownloadState.Mask.QUEUED}, ${DownloadState.Mask.DOWNLOADING})"
    )
    abstract suspend fun updateProgress(id: Int, downloaded: Long, length: Long): Int

    @Query("UPDATE HanimeDownloadEntity SET downloadedLength = :downloaded WHERE id = :id AND state != ${DownloadState.Mask.FINISHED}")
    abstract suspend fun updateDownloadedLength(id: Int, downloaded: Long): Int

    @Query("UPDATE HanimeDownloadEntity SET state = ${DownloadState.Mask.DOWNLOADING} WHERE videoCode = :videoCode AND state != ${DownloadState.Mask.FINISHED}")
    abstract suspend fun markDownloading(videoCode: String): Int

    @Query("UPDATE HanimeDownloadEntity SET state = ${DownloadState.Mask.QUEUED} WHERE videoCode = :videoCode AND state != ${DownloadState.Mask.FINISHED}")
    abstract suspend fun markQueued(videoCode: String): Int

    @Query(
        "UPDATE HanimeDownloadEntity SET state = ${DownloadState.Mask.PAUSED} WHERE videoCode = :videoCode AND state IN " +
                "(${DownloadState.Mask.UNKNOWN}, ${DownloadState.Mask.QUEUED}, ${DownloadState.Mask.DOWNLOADING})"
    )
    abstract suspend fun markPaused(videoCode: String): Int

    @Transaction
    open suspend fun updateKeepingGroup(entity: HanimeDownloadEntity): Int {
        val currentGroup = findGroupId(entity.id) ?: return 0

        val keepPaused = findState(entity.id) == DownloadState.Mask.PAUSED &&
                (entity.state == DownloadState.Unknown ||
                        entity.state == DownloadState.Queued ||
                        entity.state == DownloadState.Downloading)
        val state = if (keepPaused) DownloadState.Paused else entity.state
        return update(entity.copy(groupId = currentGroup, state = state))
    }

    @Query("UPDATE HanimeDownloadEntity SET coverUri = :coverUri WHERE (`videoCode` = :videoCode AND `quality` = :quality)")
    abstract suspend fun updateCoverUri(videoCode: String, quality: String, coverUri: String)

    @Query("UPDATE HanimeDownloadEntity SET coverUrl = :coverUrl WHERE (`videoCode` = :videoCode)")
    abstract suspend fun updateCoverUrl(videoCode: String, coverUrl: String)

    @Query(
        "SELECT groupId FROM HanimeDownloadEntity WHERE videoCode IN (:videoCodes) " +
                "AND groupId != ${DownloadGroupEntity.DEFAULT_GROUP_ID} " +
                "GROUP BY groupId ORDER BY COUNT(*) DESC LIMIT 1"
    )
    abstract suspend fun findGroupIdOfSeries(videoCodes: List<String>): Int?

}
