package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PornHoarderHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PornHoarderDatabase : RoomDatabase() {
    abstract fun pornHoarderHistoryDao(): PornHoarderHistoryDao
}
