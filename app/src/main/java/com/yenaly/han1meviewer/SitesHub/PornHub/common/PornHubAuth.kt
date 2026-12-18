package com.yenaly.han1meviewer.SitesHub.PornHub.common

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

    private fun readLoggedIn(): Boolean = runCatching {
        sp.getBoolean(KEY_LOGGED_IN, false) && !sp.getString(KEY_COOKIES, null).isNullOrBlank()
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

    /** Cookie header string from the WebView, e.g. `a=1; b=2`. */
    fun hasLoginCookie(header: String): Boolean =
        parseHeader(header).any { it.first == PornHubConstants.LOGIN_COOKIE && it.second.isNotBlank() }

    /** Stores the cookies of a finished WebView sign-in and applies them right away. */
    fun onWebLoginFinished(header: String) {
        val pairs = parseHeader(header)
        if (pairs.isEmpty()) return
        sp.edit()
            .putString(KEY_COOKIES, pairs.joinToString("; ") { "${it.first}=${it.second}" })
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
        _loggedIn.value = true
        runCatching { PornHubNetwork.get().ensureCookies() }
    }

    /** The saved session as OkHttp cookies for [domain] (host without `www.`). */
    fun savedCookies(domain: String): List<Cookie> {
        if (!readLoggedIn()) return emptyList()
        val header = runCatching { sp.getString(KEY_COOKIES, null) }.getOrNull().orEmpty()
        val expires = System.currentTimeMillis() + SESSION_LIFETIME_MS
        return parseHeader(header).mapNotNull { (name, value) ->
            runCatching {
                Cookie.Builder().name(name).value(value).domain(domain).path("/")
                    .expiresAt(expires).build()
            }.getOrNull()
        }
    }

    /** Keeps the saved copy fresh when the site rotates session cookies. */
    fun refreshFrom(current: List<Cookie>) {
        if (!readLoggedIn()) return
        val saved = runCatching { sp.getString(KEY_COOKIES, null) }.getOrNull().orEmpty()
        val names = parseHeader(saved).map { it.first }.toSet()
        if (names.isEmpty()) return
        val latest = current.filter { it.name in names }.associate { it.name to it.value }
        if (latest.isEmpty()) return
        val merged = parseHeader(saved).map { (n, v) -> n to (latest[n] ?: v) }
            .joinToString("; ") { "${it.first}=${it.second}" }
        if (merged != saved) sp.edit().putString(KEY_COOKIES, merged).apply()
    }

    fun signOut() {
        sp.edit().remove(KEY_COOKIES).putBoolean(KEY_LOGGED_IN, false).apply()
        _loggedIn.value = false
        clearWebViewCookies()
        runCatching { PornHubNetwork.get().clearCookies() }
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
