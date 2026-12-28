package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import android.webkit.CookieManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * PornHoarder account session.
 *
 * Sign-in happens on the site's own page inside a WebView (hCaptcha must be solved there), then
 * the WebView cookies are copied into the app's cookie store and the `/watchlist/` page is probed:
 * it redirects to `/login/` for anonymous visitors and shows the account page for a signed-in one.
 *
 * The cookie header is kept in private preferences (never in settings backups) and replayed into
 * the site's cookie jar before every request, so the session also survives app restarts. Android
 * drops WebView session cookies when the process dies, which is why the saved copy has to be
 * restored instead of trusting the WebView alone.
 */
object PornHoarderAuth {

    private const val KEY_COOKIES = "pornhoarder_auth_cookies"
    private const val KEY_LOGGED_IN = "pornhoarder_auth_logged_in"
    private const val KEY_USERNAME = "pornhoarder_auth_username"
    private const val SESSION_LIFETIME_MS = 90L * 24 * 60 * 60 * 1000
    private const val CALL_TIMEOUT_SECONDS = 8L
    private const val SESSION_CHECK_TIMEOUT_MS = 10_000L
    private val USER_LINK_REGEX = Regex("""href=["']/user/([^/"'?]+)/?["']""")
    private val USER_TITLE_REGEX = Regex("""aside-title[^>]*>\s*([^<]+?)\s*</h4>""")

    private val _loggedIn = MutableStateFlow(readLoggedIn())
    val loggedIn: StateFlow<Boolean> = _loggedIn.asStateFlow()

    private val _username = MutableStateFlow(readUsername())
    val username: StateFlow<String> = _username.asStateFlow()

    val isLoggedIn: Boolean get() = _loggedIn.value

    val currentUsername: String get() = _username.value

    /** Whether a cookie header was ever saved, without touching the network. */
    val hasSavedSession: Boolean get() = savedHeader().isNotBlank()

    private val sp get() = Preferences.preferenceSp

    private fun savedHeader(): String =
        runCatching { sp.getString(KEY_COOKIES, null) }.getOrNull().orEmpty()

    private fun readLoggedIn(): Boolean = runCatching {
        sp.getBoolean(KEY_LOGGED_IN, false) && hasAnyCookie(savedHeader())
    }.getOrDefault(false)

    private fun readUsername(): String =
        runCatching { sp.getString(KEY_USERNAME, null).orEmpty() }.getOrDefault("")

    private fun saveUsername(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        sp.edit().putString(KEY_USERNAME, clean).apply()
        _username.value = clean
    }

    private fun extractUsername(html: String): String {
        val fromLink = USER_LINK_REGEX.find(html)?.groupValues?.getOrNull(1)
        val raw = fromLink?.takeIf { it.isNotBlank() }
            ?: USER_TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            java.net.URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
        }.getOrDefault(raw).trim()
    }

    fun reload() {
        _loggedIn.value = readLoggedIn()
    }

    private fun parseHeader(header: String): List<Pair<String, String>> =
        header.split(';').mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) return@mapNotNull null
            val name = part.substring(0, eq).trim()
            val value = part.substring(eq + 1).trim()
            if (name.isEmpty()) null else name to value
        }

    private fun decode(header: String): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        parseHeader(header).forEach { (n, v) -> map[n] = v }
        return map
    }

    private fun encode(map: Map<String, String>): String =
        map.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun cookiesFrom(header: String, domain: String): List<Cookie> {
        val expires = System.currentTimeMillis() + SESSION_LIFETIME_MS
        return parseHeader(header)
            .filter { it.second.isNotBlank() }
            .mapNotNull { (name, value) ->
                runCatching {
                    Cookie.Builder()
                        .name(name)
                        .value(value)
                        .domain(domain)
                        .path("/")
                        .expiresAt(expires)
                        .build()
                }.getOrNull()
            }
    }

    private fun hasAnyCookie(header: String): Boolean = parseHeader(header).any { it.second.isNotBlank() }

    /** Cookie header string from the WebView, e.g. `a=1; b=2`. */
    fun webViewCookies(domain: String): List<Cookie> {
        val header = runCatching {
            CookieManager.getInstance().getCookie(PornHoarderConstants.BASE_URL)
        }.getOrNull().orEmpty()
        return cookiesFrom(header, domain)
    }

    /** The saved cookies as OkHttp cookies for [domain] (host without `www.`). */
    fun savedCookies(domain: String): List<Cookie> = cookiesFrom(savedHeader(), domain)

    /** Stores the cookies of a finished WebView sign-in and applies them right away. */
    @Synchronized
    fun onWebLoginFinished(header: String) {
        val pairs = parseHeader(header).filter { it.second.isNotBlank() }
        if (pairs.isEmpty()) return
        val merged = decode(savedHeader())
        pairs.forEach { (n, v) -> merged[n] = v }
        sp.edit()
            .putString(KEY_COOKIES, encode(merged))
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        _loggedIn.value = true
        // The WebView now holds the fresh account session: make it replace whatever anonymous
        // cookies the app collected before signing in.
        runCatching { PornHoarderNetwork.get().applyBrowserCookies() }
    }

    /** Persists the session cookies an in-app login POST just stored in the site cookie jar. */
    @Synchronized
    fun onLoginFinished() {
        val url = PornHoarderConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val fresh = runCatching { PornHoarderNetwork.get().cookiesFor(url) }.getOrDefault(emptyList())
            .filter { it.value.isNotBlank() && it.expiresAt > System.currentTimeMillis() }
        val merged = decode(savedHeader())
        fresh.forEach { merged[it.name] = it.value }
        sp.edit()
            .putString(KEY_COOKIES, encode(merged))
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        _loggedIn.value = true
    }

    /** Merges the site cookie jar back into storage so rotated session cookies are not lost. */
    @Synchronized
    fun persistFromJar() {
        val url = runCatching { PornHoarderConstants.BASE_URL.toHttpUrlOrNull() }.getOrNull() ?: return
        val fresh = runCatching { PornHoarderNetwork.get().cookiesFor(url) }.getOrDefault(emptyList())
            .filter { it.value.isNotBlank() && it.expiresAt > System.currentTimeMillis() }
        if (fresh.isEmpty()) return
        val merged = decode(savedHeader())
        fresh.forEach { merged[it.name] = it.value }
        val out = encode(merged)
        if (out != savedHeader()) {
            sp.edit().putString(KEY_COOKIES, out).apply()
        }
    }

    /**
     * Checks the saved session by opening the account page. Returns `true` when signed in,
     * `false` when the site clearly served the login page, and `null` on network errors so a
     * flaky connection never signs the user out.
     */
    suspend fun checkSession(): Boolean? = withContext(Dispatchers.IO) {
        runCatching { PornHoarderNetwork.get().ensureCookies() }
        val url = PornHoarderConstants.BASE_URL.toHttpUrlOrNull()
            ?.newBuilder()?.addPathSegment("watchlist")?.build() ?: return@withContext null
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "text/html,application/xhtml+xml")
            .cacheControl(okhttp3.CacheControl.FORCE_NETWORK)
            .build()
        val outcome = withTimeoutOrNull(SESSION_CHECK_TIMEOUT_MS) {
            runCatching {
                // Don't follow redirects: an anonymous /watchlist/ 302s to /login/, while a
                // signed-in request answers 200 with the account page. Bound the whole call so
                // a stalled connection can never leave the account screen on "Checking…".
                val client = PornHoarderNetwork.get().noRedirectClient.newBuilder()
                    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .build()
                client.newCall(request).execute().use { response ->
                    val code = response.code
                    when {
                        // A challenge or a server error says nothing about the account; keep the session.
                        code == 403 || code >= 500 -> null
                        code in 301..308 -> {
                            val location = response.header("Location").orEmpty()
                            if (location.contains("/login", ignoreCase = true)) false else true
                        }
                        code != 200 -> false
                        else -> {
                            val body = response.body?.string().orEmpty()
                            if (LOGIN_MARKERS.any { it.containsMatchIn(body) }) {
                                false
                            } else {
                                extractUsername(body).takeIf { it.isNotBlank() }?.let(::saveUsername)
                                true
                            }
                        }
                    }
                }
            }.getOrNull()
        }
        if (outcome == null) return@withContext null
        if (!outcome) {
            sp.edit().remove(KEY_USERNAME).apply()
            _username.value = ""
        }
        _loggedIn.value = outcome
        outcome
    }

    /** Clears the app-side session. Callers normally hit the site's logout endpoint first. */
    fun logout() {
        sp.edit()
            .remove(KEY_COOKIES)
            .remove(KEY_USERNAME)
            .putBoolean(KEY_LOGGED_IN, false)
            .apply()
        _loggedIn.value = false
        _username.value = ""
        runCatching { PornHoarderNetwork.get().clearCookies() }
        clearWebViewCookies()
    }

    /** Expires only PornHoarder's cookies in the WebView store; other sites keep theirs. */
    private fun clearWebViewCookies() = runCatching {
        val manager = CookieManager.getInstance()
        val base = PornHoarderConstants.BASE_URL
        val host = base.substringAfter("://").substringBefore('/').substringBefore(':')
        val domain = host.removePrefix("www.")
        manager.getCookie(base).orEmpty().split(';').forEach { part ->
            val name = part.substringBefore('=').trim()
            if (name.isEmpty()) return@forEach
            val expired = "=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/"
            manager.setCookie(base, name + expired)
            manager.setCookie(base, "$name$expired; Domain=.$domain")
        }
        manager.flush()
    }

    /** Markers that appear on PornHoarder's login page but not on the watchlist page. */
    private val LOGIN_MARKERS = listOf(
        Regex("name=.?username", RegexOption.IGNORE_CASE),
        Regex("h-captcha", RegexOption.IGNORE_CASE),
    )
}