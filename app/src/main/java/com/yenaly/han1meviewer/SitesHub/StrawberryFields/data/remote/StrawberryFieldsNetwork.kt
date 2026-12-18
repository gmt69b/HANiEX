package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.UserAgentInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.IoSafetyInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Singleton
class StrawberryFieldsNetwork @Inject constructor() {

    @Volatile private var _service: StrawberryFieldsService? = null
    @Volatile private var _client: OkHttpClient? = null
    @Volatile private var _cookieJar: StrawberryFieldsCookieJar? = null

    val baseUrl: String
        get() = StrawberryFieldsConstants.BASE_URL

    val service: StrawberryFieldsService
        get() {
            ensure()
            return _service!!
        }

    val sharedOkHttpClient: OkHttpClient
        get() {
            ensure()
            return _client!!
        }

    @Synchronized
    private fun ensure() {
        if (_service != null && _client != null) return
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(IoSafetyInterceptor)
            .addInterceptor(UserAgentInterceptor)
            .addInterceptor(UrlLoggingInterceptor())
            .cookieJar(_cookieJar ?: StrawberryFieldsCookieJar().also { _cookieJar = it })
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
        _client = client
        _service = Retrofit.Builder()
            .baseUrl("$baseUrl/")
            .client(client)
            .build()
            .create(StrawberryFieldsService::class.java)
    }

    private val streamReferers = ConcurrentHashMap<String, String>()

    fun rememberStreamReferer(slug: String, referer: String) {
        if (slug.isNotBlank() && referer.isNotBlank()) streamReferers[slug] = referer
    }

    fun streamRefererFor(slug: String): String =
        streamReferers[slug] ?: "$baseUrl/"

    fun rebuildNetwork() {
        _service = null
        _client = null
    }

    companion object {
        fun get(): StrawberryFieldsNetwork = SiteNetworkEntryPoint.get(applicationContext).strawberryFieldsNetwork()
    }
}
