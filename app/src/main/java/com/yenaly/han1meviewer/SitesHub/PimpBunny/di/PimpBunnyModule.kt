package com.yenaly.han1meviewer.SitesHub.PimpBunny.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.local.PimpBunnyDatabase
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.local.PimpBunnyHistoryDao
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyDescriptor
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyImageLoader
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyNetwork
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyRepo
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.repository.PimpBunnyHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PimpBunnyModule {

    @Provides
    @Singleton
    fun providePimpBunnyDatabase(@ApplicationContext context: Context): PimpBunnyDatabase =
        Room.databaseBuilder(
            context,
            PimpBunnyDatabase::class.java,
            "pimpbunny_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun providePimpBunnyDescriptor(
        network: dagger.Lazy<PimpBunnyNetwork>,
        imageLoader: dagger.Lazy<PimpBunnyImageLoader>,
        repo: dagger.Lazy<PimpBunnyRepo>,
        history: PimpBunnyHistoryStore,
    ): SiteDescriptor = PimpBunnyDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun providePimpBunnyHistoryDao(db: PimpBunnyDatabase): PimpBunnyHistoryDao = db.pimpBunnyHistoryDao()
}
