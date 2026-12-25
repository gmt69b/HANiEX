package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SxyprnHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SxyprnDatabase : RoomDatabase() {
    abstract fun sxyprnHistoryDao(): SxyprnHistoryDao

}
