package com.yenaly.han1meviewer.util.site

import android.content.Context
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.UserAgentInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.IoSafetyInterceptor
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.cloudflare.CloudflareChallengeInterceptor
import com.yenaly.han1meviewer.util.cloudflare.CloudflareCookieStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

open class SiteNetwork<S : Any>(
    private val serviceClass: Class<S>,
    private val baseUrlProvider: () -> String,
    private val cookieKey: String,
    private val cloudflareCookies: CloudflareCookieStore? = null,
    private val cloudflareInterceptor: ((Context) -> CloudflareChallengeInterceptor)? = null,
    private val defaultStreamReferer: () -> String = { baseUrlProvider() + "/" },
    private val defaultHeaders: Map<String, String> = emptyMap(),
    private val userAgent: String? = null,
    private val onCookiesSaved: (() -> Unit)? = null,
    private val extraInterceptors: List<okhttp3.Interceptor> = emptyList(),
    private val networkInterceptors: List<okhttp3.Interceptor> = emptyList(),
) {

    @Volatile private var _service: S? = null
    @Volatile private var _client: OkHttpClient? = null
    @Volatile private var _streamClient: OkHttpClient? = null
    @Volatile private var _cookieJar: SiteCookieJar? = null

    private val streamReferers = ConcurrentHashMap<String, String>()

    val baseUrl: String
        get() = baseUrlProvider()

    val service: S
        get() {
            ensure()
            return _service!!
        }

    val sharedOkHttpClient: OkHttpClient
        get() {
            ensure()
            return _client!!
        }

    val noRedirectClient: OkHttpClient
        get() = sharedOkHttpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    val streamClient: OkHttpClient
        get() {
            val base = sharedOkHttpClient
            return _streamClient ?: synchronized(this) {
                _streamClient ?: base.newBuilder()
                    .readTimeout(60, TimeUnit.SECONDS)
                    .apply { interceptors().removeAll { it is CloudflareChallengeInterceptor } }
                    .build()
                    .also { _streamClient = it }
            }
        }

    @Synchronized
    private fun ensure() {
        if (_service != null && _client != null) return
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(IoSafetyInterceptor)
            .apply {
                val ua = userAgent
                if (ua == null) addInterceptor(UserAgentInterceptor)
                else addInterceptor { chain ->
                    chain.proceed(chain.request().newBuilder().header("User-Agent", ua).build())
                }
            }
            .apply {
                if (defaultHeaders.isNotEmpty()) addInterceptor { chain ->
                    val rb = chain.request().newBuilder()
                    defaultHeaders.forEach { (k, v) ->
                        if (chain.request().header(k) == null) rb.header(k, v)
                    }
                    chain.proceed(rb.build())
                }
            }
            .addInterceptor(UrlLoggingInterceptor())
            .cookieJar(cookieJar())
        cloudflareInterceptor?.let { builder.addInterceptor(it(applicationContext)) }
        extraInterceptors.forEach { builder.addInterceptor(it) }
        networkInterceptors.forEach { builder.addNetworkInterceptor(it) }
        val client = builder
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
        _client = client
        _service = Retrofit.Builder()
            .baseUrl(baseUrl + "/")
            .client(client)
            .build()
            .create(serviceClass)
    }

    private fun cookieJar(): SiteCookieJar =
        _cookieJar ?: SiteCookieJar(cookieKey, cloudflareCookies, onCookiesSaved).also { _cookieJar = it }

    fun cookiesFor(url: okhttp3.HttpUrl): List<okhttp3.Cookie> {
        ensure()
        return cookieJar().loadForRequest(url)
    }

    fun rememberStreamReferer(slug: String, referer: String) {
        if (slug.isNotBlank() && referer.isNotBlank()) streamReferers[slug] = referer
    }

    fun streamRefererFor(slug: String): String =
        streamReferers[slug] ?: defaultStreamReferer()

    fun clearCookies() {
        _cookieJar?.clearCookies()
        _cookieJar = null
        rebuildNetwork()
    }

    fun rebuildNetwork() {
        _service = null
        _client = null
        _streamClient = null
    }
}
