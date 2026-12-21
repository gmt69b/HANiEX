@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.yenaly.han1meviewer.SitesHub.HentaiMama.common

import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaNetwork
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.ui.component.ImageHttp
import okhttp3.Call
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit
import dagger.Lazy

@Singleton
class HentaiMamaImageLoader @Inject constructor(
    private val hentaiMamaNetwork: Lazy<HentaiMamaNetwork>,
) {

    @Volatile
    private var cachedBase: OkHttpClient? = null

    @Volatile
    private var cachedImageClient: OkHttpClient? = null

    @Synchronized
    private fun imageClient(): OkHttpClient {
        val base = hentaiMamaNetwork.get().sharedOkHttpClient
        val existing = cachedImageClient
        if (existing != null && base === cachedBase) return existing
        val builder = base.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
        builder.interceptors().removeAll {
            it is CloudflareChallengeInterceptor || it is UrlLoggingInterceptor
        }
        val client = builder.build()
        cachedBase = base
        cachedImageClient = client
        return client
    }

    private val callFactory = Call.Factory { request -> imageClient().newCall(request) }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: build(context).also { instance = it }
        }
    }

    private fun build(context: Context): ImageLoader {
        val diskCache = DiskCache.Builder()
            .directory(
                context.cacheDir.resolve("hentaimama_image_cache").toOkioPath()
            )
            .maxSizeBytes(512L * 1024 * 1024)
            .build()

        return ImageLoader.Builder(context)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { callFactory },
                        cacheStrategy = { NoFailureCacheStrategy },
                    )
                )
            }
            .diskCache(diskCache)
            .crossfade(true)
            .build()
    }

    fun reset() {
        synchronized(this) {
            instance = null
        }
    }

    companion object {
        private fun bridge(): HentaiMamaImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).hentaiMamaImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
        fun reset() = bridge().reset()
    }
}
