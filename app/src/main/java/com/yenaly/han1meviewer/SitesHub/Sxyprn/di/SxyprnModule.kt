package com.yenaly.han1meviewer.SitesHub.Sxyprn.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.local.SxyprnDatabase
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.local.SxyprnHistoryDao
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnDescriptor
import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnImageLoader
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnNetwork
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnRepo
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.repository.SxyprnHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SxyprnModule {

    @Provides
    @Singleton
    fun provideSxyprnDatabase(@ApplicationContext context: Context): SxyprnDatabase =
        Room.databaseBuilder(
            context,
            SxyprnDatabase::class.java,
            "sxyprn_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideSxyprnDescriptor(
        network: dagger.Lazy<SxyprnNetwork>,
        imageLoader: dagger.Lazy<SxyprnImageLoader>,
        repo: dagger.Lazy<SxyprnRepo>,
        history: SxyprnHistoryStore,
    ): SiteDescriptor = SxyprnDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun provideSxyprnHistoryDao(db: SxyprnDatabase): SxyprnHistoryDao = db.sxyprnHistoryDao()
}
