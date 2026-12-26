package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface XXXParodyHDHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<XXXParodyHDHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: XXXParodyHDHistoryEntity)

    @Query("SELECT * FROM xxxparodyhd_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<XXXParodyHDHistoryEntity>>

    @Query("SELECT * FROM xxxparodyhd_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<XXXParodyHDHistoryEntity>

    @Query("SELECT * FROM xxxparodyhd_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<XXXParodyHDHistoryEntity>

    @Query("SELECT COUNT(*) FROM xxxparodyhd_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM xxxparodyhd_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM xxxparodyhd_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM xxxparodyhd_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): XXXParodyHDHistoryEntity?
}
