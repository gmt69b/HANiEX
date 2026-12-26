package com.yenaly.han1meviewer.SitesHub.LatestLeaks.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.local.LatestLeaksDatabase
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.local.LatestLeaksHistoryDao
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksDescriptor
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksImageLoader
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksNetwork
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksRepo
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.repository.LatestLeaksHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LatestLeaksModule {

    @Provides
    @Singleton
    fun provideLatestLeaksDatabase(@ApplicationContext context: Context): LatestLeaksDatabase =
        Room.databaseBuilder(
            context,
            LatestLeaksDatabase::class.java,
            "latestleaks_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideLatestLeaksDescriptor(
        network: dagger.Lazy<LatestLeaksNetwork>,
        imageLoader: dagger.Lazy<LatestLeaksImageLoader>,
        repo: dagger.Lazy<LatestLeaksRepo>,
        history: LatestLeaksHistoryStore,
    ): SiteDescriptor = LatestLeaksDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun provideLatestLeaksHistoryDao(db: LatestLeaksDatabase): LatestLeaksHistoryDao =
        db.latestLeaksHistoryDao()
}
