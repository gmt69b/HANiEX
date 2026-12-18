package com.yenaly.han1meviewer.SitesHub.PornHub.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.PornHub.data.local.PornHubDatabase
import com.yenaly.han1meviewer.SitesHub.PornHub.data.local.PornHubHistoryDao
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubDescriptor
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.SitesHub.PornHub.data.repository.PornHubHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PornHubModule {

    @Provides
    @Singleton
    fun providePornHubDatabase(@ApplicationContext context: Context): PornHubDatabase =
        Room.databaseBuilder(
            context,
            PornHubDatabase::class.java,
            "pornhub_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun providePornHubDescriptor(
        network: dagger.Lazy<PornHubNetwork>,
        imageLoader: dagger.Lazy<PornHubImageLoader>,
        repo: dagger.Lazy<PornHubRepo>,
        history: PornHubHistoryStore,
    ): SiteDescriptor = PornHubDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun providePornHubHistoryDao(db: PornHubDatabase): PornHubHistoryDao = db.pornHubHistoryDao()
}
