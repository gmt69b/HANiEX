@file:OptIn(coil3.annotation.ExperimentalCoilApi::class)

package com.yenaly.han1meviewer.SitesHub.HornySimp.common

import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteImageLoaderEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.ui.component.ImageHttp
import android.content.Context
import android.util.Log
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import coil3.request.crossfade
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote.HornySimpNetwork
import com.yenaly.han1meviewer.USER_AGENT
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

@Singleton
class HornySimpImageLoader @Inject constructor(
    private val hornySimpNetwork: HornySimpNetwork,
) {

    private fun isHornySimpHost(host: String): Boolean =
        HornySimpConstants.HOSTNAME.any { host == it || host.endsWith(".$it") }

    private val hornySimpInterceptor = Interceptor { chain ->
        val builder = chain.request().newBuilder()
            .header("Referer", "${HornySimpConstants.BASE_URL}/")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
        val clearance = HornySimpConstants.HOSTNAME.firstNotNullOfOrNull {
            CloudflareSites.hornySimp.cookies.getCloudflareCookie(it)
        }
        if (clearance != null) builder.header("Cookie", "cf_clearance=$clearance")
        val request = builder.build()
        val response = chain.proceed(request)
        if (!response.isSuccessful) {
            Log.w(TAG, "HTTP ${response.code} for ${request.url.host} (clearance cookie sent: ${clearance != null})")
        }
        response
    }

    private val hornySimpClient: OkHttpClient by lazy {
        val builder = hornySimpNetwork.sharedOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)

            .cookieJar(CookieJar.NO_COOKIES)

        builder.interceptors().removeAll { it is CloudflareChallengeInterceptor }
        builder.addInterceptor(hornySimpInterceptor).build()
    }

    private val otherClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val callFactory = Call.Factory { request ->
        val client = if (isHornySimpHost(request.url.host)) hornySimpClient else otherClient
        client.newCall(request)
    }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext, "hornysimp_image_cache").also { instance = it }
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
        private const val TAG = "HornySimpImage"
        private fun bridge(): HornySimpImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).hornySimpImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
    }
}
