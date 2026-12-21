package com.yenaly.han1meviewer.SitesHub.XFetish.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

@Singleton
class XFetishNetwork @Inject constructor(
) : SiteNetwork<XFetishService>(
    serviceClass = XFetishService::class.java,
    baseUrlProvider = { XFetishConstants.BASE_URL },
    cookieKey = "xfetish",
    cloudflareCookies = CloudflareSites.xFetish.cookies,
    cloudflareInterceptor = { CloudflareSites.xFetish.interceptor(it) },
) {

    @Volatile
    private var mediaCache: Pair<OkHttpClient, OkHttpClient>? = null

    val mediaClient: OkHttpClient
        get() {
            val base = streamClient
            mediaCache?.let { if (it.first === base) return it.second }
            return synchronized(this) {
                mediaCache?.takeIf { it.first === base }?.second
                    ?: base.newBuilder()
                        .addNetworkInterceptor(MediaHeaderInterceptor())
                        .build()
                        .also { mediaCache = base to it }
            }
        }

    private inner class MediaHeaderInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val req = chain.request()
            val site = baseUrl.toHttpUrlOrNull() ?: return chain.proceed(req)
            val host = req.url.host
            val inSite = host == site.host || host.endsWith("." + site.host)
            if (!inSite) return chain.proceed(req)

            val rb = req.newBuilder()
            val referer = req.header("Referer") ?: (baseUrl.trimEnd('/') + "/")
            rb.header("Referer", referer)

            val merged = LinkedHashMap<String, String>()
            req.header("Cookie")?.split(';')?.forEach { part ->
                val k = part.substringBefore('=').trim()
                if (k.isNotEmpty()) merged[k] = part.substringAfter('=', "").trim()
            }
            val siteCookies = cookiesFor(site)
            if (host != site.host) {
                siteCookies.filter { it.name == "PHPSESSID" || it.name.startsWith("kt_") }
                    .forEach { merged.putIfAbsent(it.name, it.value) }
            }
            merged.putIfAbsent("kt_tcookie", "1")
            merged.putIfAbsent("kt_is_visited", "1")
            val m = VIDEO_PAGE.find(referer.toHttpUrlOrNull()?.encodedPath.orEmpty())
            if (m != null) {
                merged.putIfAbsent("kt_qparams", "id%3D${m.groupValues[1]}%26dir%3D${m.groupValues[2]}")
            }
            rb.header("Cookie", merged.entries.joinToString("; ") { "${it.key}=${it.value}" })
            return chain.proceed(rb.build())
        }
    }

    companion object {
        private val VIDEO_PAGE = Regex("""^/video/(\d+)/([^/?#]+)/?$""")

        fun get(): XFetishNetwork = SiteNetworkEntryPoint.get(applicationContext).xfetishNetwork()
    }
}
