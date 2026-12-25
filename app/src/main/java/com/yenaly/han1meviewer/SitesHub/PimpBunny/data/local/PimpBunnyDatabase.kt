package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PimpBunnyHistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PimpBunnyDatabase : RoomDatabase() {
    abstract fun pimpBunnyHistoryDao(): PimpBunnyHistoryDao

}
