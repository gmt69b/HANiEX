package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.local
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PimpBunnyHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(histories: List<PimpBunnyHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: PimpBunnyHistoryEntity)

    @Query("SELECT * FROM pimpbunny_watch_history ORDER BY watchDate DESC")
    fun loadAll(): Flow<List<PimpBunnyHistoryEntity>>

    @Query("SELECT * FROM pimpbunny_watch_history ORDER BY watchDate DESC")
    suspend fun getAllHistorySync(): List<PimpBunnyHistoryEntity>

    @Query("SELECT * FROM pimpbunny_watch_history ORDER BY watchDate DESC LIMIT :limit OFFSET :offset")
    suspend fun getPage(limit: Int, offset: Int): List<PimpBunnyHistoryEntity>

    @Query("SELECT COUNT(*) FROM pimpbunny_watch_history")
    suspend fun getTotalCount(): Int

    @Query("DELETE FROM pimpbunny_watch_history")
    suspend fun deleteAll()

    @Query("DELETE FROM pimpbunny_watch_history WHERE videoCode = :videoCode")
    suspend fun deleteByVideoCode(videoCode: String)

    @Query("SELECT * FROM pimpbunny_watch_history WHERE videoCode = :videoCode LIMIT 1")
    suspend fun getByVideoCode(videoCode: String): PimpBunnyHistoryEntity?
}
