package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [XXXParodyHDHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XXXParodyHDDatabase : RoomDatabase() {
    abstract fun xxxParodyHdHistoryDao(): XXXParodyHDHistoryDao
}
