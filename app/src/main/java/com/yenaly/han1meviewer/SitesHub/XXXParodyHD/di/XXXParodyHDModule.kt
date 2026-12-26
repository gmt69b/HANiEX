package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.local.XXXParodyHDDatabase
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.local.XXXParodyHDHistoryDao
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDDescriptor
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDImageLoader
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDNetwork
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDRepo
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.repository.XXXParodyHDHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object XXXParodyHDModule {

    @Provides
    @Singleton
    fun provideXXXParodyHDDatabase(@ApplicationContext context: Context): XXXParodyHDDatabase =
        Room.databaseBuilder(
            context,
            XXXParodyHDDatabase::class.java,
            "xxxparodyhd_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun provideXXXParodyHDDescriptor(
        network: dagger.Lazy<XXXParodyHDNetwork>,
        imageLoader: dagger.Lazy<XXXParodyHDImageLoader>,
        repo: dagger.Lazy<XXXParodyHDRepo>,
        history: XXXParodyHDHistoryStore,
    ): SiteDescriptor = XXXParodyHDDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun provideXXXParodyHDHistoryDao(db: XXXParodyHDDatabase): XXXParodyHDHistoryDao =
        db.xxxParodyHdHistoryDao()
}
