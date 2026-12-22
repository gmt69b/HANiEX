package com.yenaly.han1meviewer.SitesHub.PornHub.common

import android.webkit.CookieManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import okhttp3.Cookie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pornhub account session.
 *
 * Sign-in happens on the official page inside a WebView; the cookies it sets are copied here,
 * kept in the app's private preferences (never in settings backups) and replayed into the
 * site's cookie jar on every request, so the session survives app restarts.
 */
object PornHubAuth {

    private const val KEY_COOKIES = "pornhub_auth_cookies"
    private const val KEY_LOGGED_IN = "pornhub_auth_logged_in"
    private const val SESSION_LIFETIME_MS = 90L * 24 * 60 * 60 * 1000

    private val sp get() = Preferences.preferenceSp

    private val _loggedIn = MutableStateFlow(readLoggedIn())
    val loggedIn: StateFlow<Boolean> = _loggedIn.asStateFlow()

    val isLoggedIn: Boolean get() = _loggedIn.value

    private fun savedHeader(): String =
        runCatching { sp.getString(KEY_COOKIES, null) }.getOrNull().orEmpty()

    private fun readLoggedIn(): Boolean = runCatching {
        sp.getBoolean(KEY_LOGGED_IN, false) && hasLoginCookie(savedHeader())
    }.getOrDefault(false)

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
            .filter { it.first !in PornHubConstants.NEVER_PERSIST_NAMES && it.second.isNotBlank() }
            .mapNotNull { (name, value) ->
                runCatching {
                    Cookie.Builder().name(name).value(value).domain(domain).path("/")
                        .expiresAt(expires).build()
                }.getOrNull()
            }
    }

    /** Cookie header string from the WebView, e.g. `a=1; b=2`. */
    fun hasLoginCookie(header: String): Boolean =
        parseHeader(header).any { it.first == PornHubConstants.LOGIN_COOKIE && it.second.isNotBlank() }

    /** Stores the cookies of a finished WebView sign-in and applies them right away. */
    @Synchronized
    fun onWebLoginFinished(header: String) {
        val pairs = parseHeader(header)
            .filter { it.first !in PornHubConstants.NEVER_PERSIST_NAMES && it.second.isNotBlank() }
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
        val _ = runCatching { PornHubNetwork.get().applyBrowserCookies() }
    }

    /**
     * The saved cookies as OkHttp cookies for [domain] (host without `www.`). This covers the
     * signed-in session and the browser cookies of anonymous visitors alike, so neither has to
     * start from scratch after the app is restarted.
     */
    fun savedCookies(domain: String): List<Cookie> = cookiesFrom(savedHeader(), domain)

    /** Pornhub cookies currently held by the WebView store (kept across restarts by Android). */
    fun webViewCookies(domain: String): List<Cookie> {
        val header = runCatching {
            CookieManager.getInstance().getCookie(PornHubConstants.BASE_URL)
        }.getOrNull().orEmpty()
        return cookiesFrom(header, domain)
    }

    /**
     * Puts the saved session back into the WebView's cookie store when the WebView no longer has
     * it. Android drops a WebView's session cookies when the app process dies, so after the app
     * was closed for a while the WebView is anonymous while the app still holds the account. A
     * page loaded in that anonymous WebView (the warm-up) hands back anonymous cookies, and those
     * used to replace the signed-in ones, which is what logged people out. With the saved session
     * restored first, the WebView and the HTTP client stay on the same account.
     */
    fun restoreWebViewSession() {
        val _ = runCatching {
            val saved = savedHeader()
            if (!hasLoginCookie(saved)) return
            val manager = CookieManager.getInstance()
            val base = PornHubConstants.BASE_URL
            val current = manager.getCookie(base).orEmpty()
            if (hasLoginCookie(current)) return
            val host = base.substringAfter("://").substringBefore('/').substringBefore(':')
            val domain = host.removePrefix("www.")
            val secure = if (base.startsWith("https")) "; Secure" else ""
            val maxAge = SESSION_LIFETIME_MS / 1000
            val expired = "=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/"
            parseHeader(saved)
                .filter { it.first !in PornHubConstants.NEVER_PERSIST_NAMES && it.second.isNotBlank() }
                .forEach { (name, value) ->
                    // Drop an anonymous copy first (host-only and domain-wide), so the page never
                    // sees two cookies with the same name.
                    manager.setCookie(base, name + expired)
                    manager.setCookie(base, "$name$expired; Domain=.$domain")
                    manager.setCookie(base, "$name=$value; Path=/; Domain=.$domain; Max-Age=$maxAge$secure")
                }
            manager.flush()
        }
    }

    /**
     * Keeps the saved copy fresh. Every cookie the site hands out is kept (not only the ones that
     * existed at sign-in), so rotated and newly issued session cookies survive a restart.
     */
    @Synchronized
    fun refreshFrom(current: List<Cookie>) {
        val now = System.currentTimeMillis()
        val fresh = current.filter {
            it.name !in PornHubConstants.NEVER_PERSIST_NAMES && it.value.isNotBlank() && it.expiresAt > now
        }
        if (fresh.isEmpty()) return
        val saved = savedHeader()
        val merged = decode(saved)
        fresh.forEach { merged[it.name] = it.value }
        val out = encode(merged)
        if (out != saved) sp.edit().putString(KEY_COOKIES, out).apply()
    }

    fun signOut() {
        sp.edit().remove(KEY_COOKIES).putBoolean(KEY_LOGGED_IN, false).apply()
        _loggedIn.value = false
        clearWebViewCookies()
        val _ = runCatching { PornHubNetwork.get().clearCookies() }
    }

    /** Expires only Pornhub's cookies in the WebView store; other sites keep theirs. */
    private fun clearWebViewCookies() = runCatching {
        val manager = android.webkit.CookieManager.getInstance()
        val base = PornHubConstants.BASE_URL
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
}
