package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [LatestLeaksHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LatestLeaksDatabase : RoomDatabase() {
    abstract fun latestLeaksHistoryDao(): LatestLeaksHistoryDao
}
