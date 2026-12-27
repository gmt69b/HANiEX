@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import android.content.Context
import android.util.Log
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import com.yenaly.han1meviewer.ui.component.ImageHttp
import com.yenaly.han1meviewer.util.applicationContext
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PornHoarderImageLoader @Inject constructor(
    private val pornHoarderNetwork: PornHoarderNetwork,
) {

    private fun isSiteImageHost(host: String): Boolean {
        val h = host.lowercase()
        return PornHoarderConstants.HOSTNAME.any { h == it || h.endsWith(".$it") } ||
            h == "pornhoarder.org" || h.endsWith(".pornhoarder.org") ||
            h == "pornhoarder.tv" || h.endsWith(".pornhoarder.tv") ||
            h == "pornhoarder.pics" || h.endsWith(".pornhoarder.pics") ||
            h == "pornhoarder.pictures" || h.endsWith(".pornhoarder.pictures") ||
            h == "wp.com" || h.endsWith(".wp.com") ||
            h == "pandanetwork.club" || h.endsWith(".pandanetwork.club")
    }

    private val siteImageInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("Referer", "${PornHoarderConstants.BASE_URL}/")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
            .build()
        val response = chain.proceed(request)
        if (!response.isSuccessful) {
            Log.w(TAG, "HTTP ${response.code} for ${request.url.host}")
        }
        response
    }

    private val siteClient: OkHttpClient by lazy {
        pornHoarderNetwork.sharedOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .cookieJar(CookieJar.NO_COOKIES)
            .addInterceptor(siteImageInterceptor)
            .build()
    }

    private val otherClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val callFactory = Call.Factory { request ->
        val client = if (isSiteImageHost(request.url.host)) siteClient else otherClient
        client.newCall(request)
    }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext, "pornhoarder_image_cache").also { instance = it }
        }

    private fun build(context: Context, cacheDirName: String): ImageLoader {
        val builder = ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { callFactory }, cacheStrategy = { NoFailureCacheStrategy }))
            }
            .crossfade(true)
        builder.diskCache(
            DiskCache.Builder()
                .directory(context.cacheDir.resolve(cacheDirName).toOkioPath())
                .maxSizeBytes(256L * 1024 * 1024)
                .build()
        )
        return builder.build()
    }

    companion object {
        private const val TAG = "PornHoarderImage"
        private fun bridge(): PornHoarderImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).pornHoarderImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
    }
}
