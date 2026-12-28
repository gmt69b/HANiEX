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
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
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
        return PornHoarderConstants.isPornHoarderHost(h) ||
            h == "pornhoarder.pics" || h.endsWith(".pornhoarder.pics") ||
            h == "pornhoarder.pictures" || h.endsWith(".pornhoarder.pictures") ||
            h == "wp.com" || h.endsWith(".wp.com") ||
            h == "pandanetwork.club" || h.endsWith(".pandanetwork.club")
    }

    private val siteImageInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
            .header("Referer", "${PornHoarderConstants.BASE_URL}/")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
        val clearance = CloudflareSites.pornHoarder.cookies.getCloudflareCookie(original.url.host)
            ?: if (PornHoarderConstants.isPornHoarderHost(original.url.host)) {
                CloudflareSites.pornHoarder.cookies.getCloudflareCookie(
                    PornHoarderConstants.hostOf(PornHoarderConstants.BASE_URL)
                )
            } else {
                null
            }
        if (!clearance.isNullOrBlank()) builder.header("Cookie", "cf_clearance=$clearance")
        val request = builder.build()
        val response = chain.proceed(request)
        if (!response.isSuccessful) {
            Log.w(TAG, "HTTP ${response.code} for ${request.url.host} (clearance: ${!clearance.isNullOrBlank()})")
        }
        response
    }

    private val siteClient: OkHttpClient by lazy {
        val builder = pornHoarderNetwork.sharedOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .cookieJar(CookieJar.NO_COOKIES)
        // Image requests must not launch the interactive verification screen.
        builder.interceptors().removeAll { it is CloudflareChallengeInterceptor }
        builder.addInterceptor(siteImageInterceptor).build()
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
