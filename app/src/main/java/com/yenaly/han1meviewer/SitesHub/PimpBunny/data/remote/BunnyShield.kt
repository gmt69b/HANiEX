package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import android.webkit.CookieManager
import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.util.concurrent.ConcurrentHashMap

private fun isSiteHost(host: String): Boolean =
    host == android.net.Uri.parse(PimpBunnyConstants.BASE_URL).host

/**
 * Network interceptor: shares the WebView's cookies (shield pass and sign-in) and user agent
 * with OkHttp, and adds the age-gate cookie.
 */
internal object PimpBunnyCookieInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        val host = request.url.host
        if (!isSiteHost(host) && !host.endsWith(".${android.net.Uri.parse(PimpBunnyConstants.BASE_URL).host}")) {
            return chain.proceed(request)
        }
        val manager = CookieManager.getInstance()
        val cookies = LinkedHashMap<String, String>()
        listOf(request.header("Cookie"), manager.getCookie(url)).forEach { header ->
            header.orEmpty().split(';').forEach { part ->
                val name = part.substringBefore('=').trim()
                if (name.isNotEmpty()) cookies[name] = part.substringAfter('=', "").trim()
            }
        }
        cookies.putIfAbsent("is_age_ok", "1")
        cookies.putIfAbsent("ageVerified", "true")
        val response = chain.proceed(
            request.newBuilder()
                .header("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
                .header("User-Agent", PimpBunnyWebSession.userAgent)
                .build()
        )
        response.headers("Set-Cookie").forEach { manager.setCookie(url, it) }
        return response
    }
}

/**
 * Application interceptor: when Bunny Shield rejects a direct request (401/403 or a
 * challenge page), the request is repeated through the WebView.
 */
internal class BunnyShieldInterceptor : Interceptor {

    private val redirects = ConcurrentHashMap<String, String>()

    /** Set after the first rejection, so later requests do not waste a round trip. */
    @Volatile
    private var useBrowser = false

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isSiteHost(request.url.host)) return chain.proceed(request)
        val video = request.url.encodedPath.startsWith("/get_video/")
        if (video) {
            redirects[request.url.toString()]?.let {
                return chain.proceed(request.newBuilder().url(it).build())
            }
        }
        if (!video && useBrowser) return viaBrowser(chain)
        val response = chain.proceed(request)
        if (!blocked(response)) return response
        response.close()
        if (video) {
            val target = PimpBunnyWebSession.resolveRedirect(request.url.toString())
                ?: return chain.proceed(request)
            redirects[request.url.toString()] = target
            return chain.proceed(request.newBuilder().url(target).build())
        }
        useBrowser = true
        return viaBrowser(chain)
    }

    private fun blocked(response: Response): Boolean {
        if (response.code == 401 || response.code == 403) return true
        if (!response.header("Content-Type").orEmpty().contains("text/html", true)) return false
        return response.peekBody(20_000L).string().contains("data-pow=\"")
    }

    private fun viaBrowser(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val body = request.body?.let { Buffer().also(it::writeTo).readUtf8() }
        val result = PimpBunnyWebSession.fetch(
            request.url.toString(),
            request.method,
            request.body?.contentType()?.toString(),
            body,
        )
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(result.code)
            .message("browser")
            .header("Content-Type", result.contentType)
            .body(result.body.toResponseBody(result.contentType.toMediaTypeOrNull()))
            .build()
    }
}
