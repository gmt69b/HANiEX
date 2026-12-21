@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.yenaly.han1meviewer.SitesHub.RouVideo.common

import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.ui.component.ImageHttp
import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.RouVideo.data.remote.RouVideoNetwork
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import dagger.Lazy

@Singleton
class RouVideoImageLoader @Inject constructor(
    private val rouVideoNetwork: Lazy<RouVideoNetwork>,
) {

    private val refererInterceptor = Interceptor { chain ->
        chain.proceed(
            chain.request().newBuilder()
                .header("Referer", RouVideoConstants.REFERER)
                .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
                .build()
        )
    }

    @Volatile
    private var cachedBase: OkHttpClient? = null

    @Volatile
    private var cachedImageClient: OkHttpClient? = null

    @Synchronized
    private fun imageClient(): OkHttpClient {
        val base = rouVideoNetwork.get().sharedOkHttpClient
        val existing = cachedImageClient
        if (existing != null && base === cachedBase) return existing
        val builder = base.newBuilder().dispatcher(ImageHttp.dispatcher()).cookieJar(CookieJar.NO_COOKIES)
        builder.interceptors().removeAll { it is CloudflareChallengeInterceptor }
        val client = builder.addInterceptor(refererInterceptor).build()
        cachedBase = base
        cachedImageClient = client
        return client
    }

    private val callFactory = Call.Factory { request -> imageClient().newCall(request) }

    fun isCoverUrl(url: HttpUrl): Boolean {
        val path = url.encodedPath
        return path.startsWith("/m/") && path.contains("/rs:")
    }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

    private fun build(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { callFactory }, cacheStrategy = { NoFailureCacheStrategy }))
            }
            .diskCache(
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("rouvideo_image_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            )
            .crossfade(true)
            .build()

    companion object {
        private fun bridge(): RouVideoImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).rouVideoImageLoader()

        fun isCoverUrl(url: HttpUrl): Boolean = bridge().isCoverUrl(url)
        fun get(context: Context): ImageLoader = bridge().get(context)
    }
}
