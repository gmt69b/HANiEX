package com.yenaly.han1meviewer.SitesHub.SupJav.common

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
import coil3.request.crossfade
import com.yenaly.han1meviewer.logic.network.NoFailureCacheStrategy
import com.yenaly.han1meviewer.SitesHub.SupJav.data.remote.SupJavNetwork
import com.yenaly.han1meviewer.USER_AGENT
import okhttp3.Call
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import java.util.concurrent.TimeUnit

@Singleton
class SupJavImageLoader @Inject constructor(
    private val supJavNetwork: SupJavNetwork,
) {

    private fun isSupJavHost(host: String): Boolean =
        SupJavConstants.HOSTNAME.any { host == it || host.endsWith(".$it") }

    private fun isJavchuHost(host: String): Boolean =
        host == "javchu.com" || host.endsWith(".javchu.com")

    private val supJavInterceptor = Interceptor { chain ->
        val builder = chain.request().newBuilder()
            .header("Referer", "${SupJavConstants.BASE_URL}/")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "image/webp,image/apng,image/jpeg,image/png,*/*;q=0.8")
        val clearance = SupJavConstants.HOSTNAME.firstNotNullOfOrNull {
            CloudflareSites.supJav.cookies.getCloudflareCookie(it)
        }
        if (clearance != null) builder.header("Cookie", "cf_clearance=$clearance")
        val request = builder.build()
        val response = chain.proceed(request)
        if (!response.isSuccessful) {
            Log.w(TAG, "HTTP ${response.code} for ${request.url.host} (clearance cookie sent: ${clearance != null})")
        }
        response
    }

    private val supJavClient: OkHttpClient by lazy {
        val builder = supJavNetwork.sharedOkHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)

            .cookieJar(CookieJar.NO_COOKIES)

        builder.interceptors().removeAll { it is CloudflareChallengeInterceptor }
        builder.addInterceptor(supJavInterceptor).build()
    }

    private val otherClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .dispatcher(ImageHttp.dispatcher())
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                if (isJavchuHost(request.url.host) && request.header("Referer") == null) {
                    chain.proceed(request.newBuilder().header("Referer", JAVCHU_REFERER).build())
                } else if (request.header("Referer") == null &&
                    com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoImageLoader.isCoverUrl(request.url)
                ) {

                    chain.proceed(
                        request.newBuilder()
                            .header("Referer", com.yenaly.han1meviewer.SitesHub.RouVideo.common.RouVideoConstants.REFERER)
                            .build()
                    )
                } else if (request.header("Referer") == null &&
                    com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterImageLoader.isCoverUrl(request.url)
                ) {
                    chain.proceed(
                        request.newBuilder()
                            .header("Referer", com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants.REFERER)
                            .build()
                    )
                } else {
                    chain.proceed(request)
                }
            }
            .build()
    }

    private fun isStrawberryHost(host: String): Boolean = runCatching {
        com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryUrlUtils.isStrawberryHost(host) ||
            host.equals(
                com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants.getPrimaryHost(),
                ignoreCase = true,
            )
    }.getOrDefault(false)

    private val callFactory = Call.Factory { request ->
        val host = request.url.host
        val client = when {
            isSupJavHost(host) -> supJavClient

            isStrawberryHost(host) -> runCatching {
                com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryNetwork.get().imageClient()
            }.getOrDefault(otherClient)
            else -> otherClient
        }
        client.newCall(request)
    }

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: build(context.applicationContext, "supjav_image_cache").also { instance = it }
        }

    fun buildGlobal(context: Context): ImageLoader = build(context.applicationContext, null)

    @OptIn(coil3.annotation.ExperimentalCoilApi::class)
    private fun build(context: Context, cacheDirName: String?): ImageLoader {
        val builder = ImageLoader.Builder(context)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { callFactory },
                        cacheStrategy = { NoFailureCacheStrategy },
                    )
                )
            }
            .crossfade(true)
        if (cacheDirName != null) {
            builder.diskCache(
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve(cacheDirName).toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            )
        }
        return builder.build()
    }

    companion object {
        private const val TAG = "SupJavImage"
        private const val JAVCHU_REFERER = "https://javchu.com/"
        private fun bridge(): SupJavImageLoader =
            SiteImageLoaderEntryPoint.get(applicationContext).supJavImageLoader()

        fun get(context: Context): ImageLoader = bridge().get(context)
        fun buildGlobal(context: Context): ImageLoader = bridge().buildGlobal(context)
    }
}
