package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LatestLeaksHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<LatestLeaksHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: LatestLeaksHistoryEntity)

    @Query("SELECT * FROM latestleaks_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<LatestLeaksHistoryEntity>>

    @Query("SELECT * FROM latestleaks_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<LatestLeaksHistoryEntity>

    @Query("SELECT * FROM latestleaks_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<LatestLeaksHistoryEntity>

    @Query("SELECT COUNT(*) FROM latestleaks_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM latestleaks_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM latestleaks_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM latestleaks_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): LatestLeaksHistoryEntity?
}
