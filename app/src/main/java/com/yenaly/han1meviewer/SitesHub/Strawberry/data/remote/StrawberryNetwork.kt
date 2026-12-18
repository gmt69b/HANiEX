package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberrySitePreferences
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.interceptor.UrlLoggingInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.UserAgentInterceptor
import com.yenaly.han1meviewer.logic.network.interceptor.IoSafetyInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import dagger.Lazy
import com.yenaly.han1meviewer.util.ignoreErrors

@Singleton
class StrawberryNetwork @Inject constructor(
    @ApplicationContext private val context: Context,
    private val strawberryCookieManager: Lazy<StrawberryCookieManager>,
) {

    @Volatile
    private var _service: StrawberryService? = null
    @Volatile
    private var _baseUrl: String? = null
    @Volatile
    private var _client: OkHttpClient? = null
    @Volatile
    private var _cookieJar: StrawberryCookieJar? = null
    @Volatile
    private var lastSavedCookieSnapshot: String? = null

    val baseUrl: String
        get() = com.yenaly.han1meviewer.Preferences.strawberryBaseUrl

    val service: StrawberryService
        get() {
            val current = baseUrl
            if (_service == null || _baseUrl != current) {
                _baseUrl = current
                _service = createService(current)
            }
            return _service!!
        }

    val sharedOkHttpClient: OkHttpClient
        get() {
            if (_client == null) service
            return _client!!
        }

    @Volatile
    private var _imageClient: OkHttpClient? = null
    @Volatile
    private var _imageClientParent: OkHttpClient? = null

    fun imageClient(): OkHttpClient {
        val parent = sharedOkHttpClient
        _imageClient?.let { if (_imageClientParent === parent) return it }
        return synchronized(this) {
            _imageClient?.let { if (_imageClientParent === parent) return@synchronized it }
            val built = parent.newBuilder()
                .connectTimeout(40, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .dispatcher(
                    okhttp3.Dispatcher().apply {
                        maxRequests = 24
                        maxRequestsPerHost = 8
                    }
                )
                .addNetworkInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                        .header("Sec-Fetch-Dest", "image")
                        .header("Sec-Fetch-Mode", "no-cors")
                        .build()
                    val resp = chain.proceed(req)
                    val isImage = resp.header("Content-Type").orEmpty()
                        .startsWith("image/", ignoreCase = true)
                    if (resp.isSuccessful && isImage) {

                        resp.newBuilder()
                            .removeHeader("Pragma")
                            .removeHeader("Expires")
                            .header("Cache-Control", "public, max-age=86400")
                            .build()
                    } else resp
                }
                .build()
            _imageClient = built
            _imageClientParent = parent
            built
        }
    }

    private fun createService(base: String): StrawberryService {
        val client = createOkHttpClient(base)
        _client = client
        return Retrofit.Builder()
            .baseUrl(base)
            .client(client)
            .build()
            .create(StrawberryService::class.java)
    }

    private fun createOkHttpClient(base: String): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .dispatcher(
                okhttp3.Dispatcher().apply {
                    maxRequests = 8
                    maxRequestsPerHost = 3
                }
            )
            .addInterceptor(IoSafetyInterceptor)
            .addInterceptor(StrawberryRateLimitInterceptor())
            .addInterceptor(UserAgentInterceptor)
            .addInterceptor(UrlLoggingInterceptor())
            .addInterceptor { chain ->
                val request = chain.request()
                val isNavigation = request.method == "GET" &&
                        (request.header("Accept")?.contains("text/html") == true)
                val builder = request.newBuilder()
                    .addHeader("Origin", base.trimEnd('/'))
                    .addHeader("Referer", base)
                    .addHeader(
                        "Accept",
                        "text/html,application/xhtml+xml,application/xml;q=0.9," +
                                "image/avif,image/webp,image/apng,*/*;q=0.8",
                    )
                    .addHeader("Accept-Language", "en-US,en;q=0.9")
                    .addHeader("Upgrade-Insecure-Requests", "1")
                    .addHeader("Sec-Fetch-Dest", if (isNavigation) "document" else "empty")
                    .addHeader("Sec-Fetch-Mode", if (isNavigation) "navigate" else "cors")
                    .addHeader("Sec-Fetch-Site", "same-origin")
                    .addHeader("Cache-Control", "no-cache")
                    .build()
                chain.proceed(builder)
            }
            .addInterceptor { chain ->
                val response = chain.proceed(chain.request())
                val url = response.request.url.toString()
                val code = response.code
                val body = runCatching {
                    if (code in 200..299) response.peekBody(128 * 1024).string() else null
                }.getOrNull()
                val contentType = response.header("Content-Type").orEmpty()
                if (!contentType.startsWith("image/", ignoreCase = true)) {
                    ignoreErrors { persistJarIfChanged(url, code, body) }
                }
                response
            }
            .cookieJar(getOrCreateCookieJar())
            .dns(HDns())
            .proxySelector(HProxySelector())
            .build()
    }

    private fun getOrCreateCookieJar(): StrawberryCookieJar {
        return _cookieJar ?: synchronized(this) {
            _cookieJar ?: StrawberryCookieJar().also {
                val raw = strawberryCookieManager.get().cookiesRaw
                it.seed(strawberryCookieManager.get().parseToCookies(raw, baseUrl))
                lastSavedCookieSnapshot = raw
                _cookieJar = it
            }
        }
    }

    private fun persistJarIfChanged(url: String, code: Int, body: String?) {
        if (url.contains("/login.php", ignoreCase = true)) return
        if (code in 300..399) return
        if (body != null) {
            if (body.contains("<title>Log in", ignoreCase = true) ||
                body.contains("<title>Login", ignoreCase = true)
            ) return
            if (body.contains("login.php", ignoreCase = true) &&
                !body.contains("nav-username", ignoreCase = true) &&
                !body.contains("/exit.php", ignoreCase = true)
            ) return
        }
        val jar = _cookieJar ?: return
        val snapshot = jar.snapshotJson()
        if (snapshot.isBlank()) return
        if (snapshot == lastSavedCookieSnapshot) return
        lastSavedCookieSnapshot = snapshot
        strawberryCookieManager.get().persistOnly(snapshot)
        android.util.Log.d("StrawberryNetwork", "Persisted cookie jar (${snapshot.length} chars)")
    }

    fun refreshCookieJar() {
        val raw = strawberryCookieManager.get().cookiesRaw
        val parsed = strawberryCookieManager.get().parseToCookies(raw, baseUrl)
        if (parsed.isEmpty()) {
            android.util.Log.w(
                "StrawberryNetwork",
                "refreshCookieJar: parse yielded 0 cookies — keeping existing jar",
            )
            return
        }
        val jar = getOrCreateCookieJar()
        jar.clearCookies()
        jar.seed(parsed)
        lastSavedCookieSnapshot = raw
        android.util.Log.d(
            "StrawberryNetwork",
            "refreshCookieJar: seeded ${parsed.size} cookies names=" +
                    parsed.map { "${it.name}@${it.path}" },
        )
    }

    fun snapshotCookies(): String {
        val jar = getOrCreateCookieJar()
        return jar.snapshotJson()
    }

    fun normalizeUrl(path: String): String {
        return when {
            path.startsWith("http://") || path.startsWith("https://") -> path
            path.startsWith("//") -> "http:$path"
            path.startsWith("/") -> baseUrl.trimEnd('/') + path
            else -> baseUrl.trimEnd('/') + "/" + path
        }
    }

    fun clearCookies() {
        _cookieJar?.clearCookies()
        _cookieJar = null
        lastSavedCookieSnapshot = ""
    }

    fun rebuildNetwork() {
        _service = null
        _baseUrl = null
        _client = null
        _cookieJar?.let {
            it.clearCookies()
            val raw = strawberryCookieManager.get().cookiesRaw
            val parsed = strawberryCookieManager.get().parseToCookies(raw, baseUrl)
            if (parsed.isNotEmpty()) {
                it.seed(parsed)
                lastSavedCookieSnapshot = raw
            }
        }
    }

    companion object {
        fun get(): StrawberryNetwork = SiteNetworkEntryPoint.get(applicationContext).strawberryNetwork()
    }
}
