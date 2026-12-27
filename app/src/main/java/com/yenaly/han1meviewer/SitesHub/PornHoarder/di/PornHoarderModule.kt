package com.yenaly.han1meviewer.SitesHub.PornHoarder.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local.PornHoarderDatabase
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.local.PornHoarderHistoryDao
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderDescriptor
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderImageLoader
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.repository.PornHoarderHistoryStore
import com.yenaly.han1meviewer.sites.SiteDescriptor
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PornHoarderModule {

    @Provides
    @Singleton
    fun providePornHoarderDatabase(@ApplicationContext context: Context): PornHoarderDatabase =
        Room.databaseBuilder(
            context,
            PornHoarderDatabase::class.java,
            "pornhoarder_history.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    @IntoSet
    @Singleton
    fun providePornHoarderDescriptor(
        network: dagger.Lazy<PornHoarderNetwork>,
        imageLoader: dagger.Lazy<PornHoarderImageLoader>,
        repo: dagger.Lazy<PornHoarderRepo>,
        history: PornHoarderHistoryStore,
    ): SiteDescriptor = PornHoarderDescriptor.create(network, imageLoader, repo, history)

    @Provides
    fun providePornHoarderHistoryDao(db: PornHoarderDatabase): PornHoarderHistoryDao =
        db.pornHoarderHistoryDao()
}
