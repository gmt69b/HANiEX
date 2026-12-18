package com.yenaly.han1meviewer.SitesHub.PornHub.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PornHubHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PornHubDatabase : RoomDatabase() {
    abstract fun pornHubHistoryDao(): PornHubHistoryDao

}
