package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.DESKTOP_USER_AGENT
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSettings
import com.yenaly.han1meviewer.util.site.SiteCookieJar
import com.yenaly.han1meviewer.util.site.SiteNetwork
import okhttp3.Cookie
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import retrofit2.Retrofit
import java.net.InetAddress
import java.net.UnknownHostException

@Singleton
class PornHubNetwork @Inject constructor() : SiteNetwork<PornHubService>(
    serviceClass = PornHubService::class.java,
    baseUrlProvider = { PornHubConstants.BASE_URL },
    cookieKey = COOKIE_KEY,
    defaultHeaders = mapOf("Accept-Language" to "en-US,en;q=0.9"),
    // The parser reads the desktop layout, so identify as a desktop browser (the mobile
    // user agent made Pornhub answer with markup the parser cannot read).
    userAgent = DESKTOP_USER_AGENT,
    // Every response may rotate the session cookies; save them right away, not only after the
    // calls that remember to do it, so the saved account session is never behind.
    onCookiesSaved = { persistFromJar() },
) {

    /**
     * Writes the age-gate cookies (and the chosen Hottest region, if any) into the site's cookie
     * store, then replays a saved account session if the store does not already have it. The
     * store is shared by [COOKIE_KEY], so a second [SiteCookieJar] on the same key writes into
     * the one the client reads from. Cheap to call before every request, and it re-seeds after
     * `clearCookies()`.
     *
     * Gate cookies are only written when the store does not have them yet: the site refreshes
     * them itself, and forcing our value on every request is what used to push signed-in
     * sessions back to the age gate. Saved copies never restore gate cookies; they bring back
     * the session and browser cookies (also for visitors who never signed in).
     */
    fun ensureCookies() {
        val url = PornHubConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val domain = url.host.removePrefix("www.")
        val expires = System.currentTimeMillis() + ONE_YEAR_MS
        fun cookie(name: String, value: String) = Cookie.Builder()
            .name(name).value(value).domain(domain).path("/").expiresAt(expires).build()
        val jar = SiteCookieJar(COOKIE_KEY)
        val known = jar.loadForRequest(url).map { it.name }.toHashSet()
        val cookies = mutableListOf<Cookie>()
        fun addIfMissing(c: Cookie) {
            if (known.add(c.name)) cookies += c
        }
        PornHubConstants.GATE_COOKIES.forEach { (n, v) -> addIfMissing(cookie(n, v)) }
        // The region is a user setting, so it always follows the setting.
        PornHubSettings.country.takeIf { it.isNotBlank() }
            ?.let { cookies += cookie(PornHubConstants.COUNTRY_COOKIE, it) }
        // Session and browser cookies kept from earlier runs (anonymous visitors included), then
        // whatever the WebView store holds. Never overwrite a cookie the site already refreshed.
        PornHubAuth.savedCookies(domain).forEach(::addIfMissing)
        PornHubAuth.webViewCookies(domain).forEach(::addIfMissing)
        if (cookies.isNotEmpty()) jar.saveFromResponse(url, cookies)
    }

    /**
     * Copies the WebView's Pornhub cookies into the site's cookie store. Used right after a
     * sign-in and after a browser warm-up, when the WebView holds the freshest session.
     *
     * With [preferBrowser] the WebView's values replace the ones in the store, with one exception:
     * an anonymous WebView never replaces a signed-in session (that mix of cookies is what logged
     * people out). Without it the WebView only fills in what the store lacks, which is what
     * happens at app start, where the saved session is the newer one.
     */
    fun applyBrowserCookies(preferBrowser: Boolean = true) {
        val url = PornHubConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val domain = url.host.removePrefix("www.")
        val fromBrowser = PornHubAuth.webViewCookies(domain)
        if (fromBrowser.isNotEmpty()) {
            val jar = SiteCookieJar(COOKIE_KEY)
            val inStore = jar.loadForRequest(url)
            val signedInHere = inStore.any { it.name == PornHubConstants.LOGIN_COOKIE }
            val browserSignedIn = fromBrowser.any { it.name == PornHubConstants.LOGIN_COOKIE }
            val replace = preferBrowser && (browserSignedIn || !signedInHere)
            val toSave = if (replace) {
                fromBrowser
            } else {
                val known = inStore.mapTo(HashSet()) { it.name }
                fromBrowser.filter { it.name !in known }
            }
            if (toSave.isNotEmpty()) jar.saveFromResponse(url, toSave)
        }
        ensureCookies()
        persistSession()
    }

    /** Copies refreshed cookies back to storage so sessions (signed in or not) outlive restarts. */
    fun persistSession() = persistFromJar()

    /** Changes the Hottest region; resets the cookie store so "Auto" really means automatic. */
    fun applyCountry(code: String) {
        PornHubSettings.country = code
        clearCookies()
        ensureCookies()
    }

    /**
     * A service that resolves names over DNS-over-HTTPS. Used as a second attempt when the
     * system resolver fails, which is how many ISPs block the site.
     */
    fun fallbackService(): PornHubService {
        val client = sharedOkHttpClient.newBuilder().dns(fallbackDns).build()
        return Retrofit.Builder()
            .baseUrl(baseUrl + "/")
            .client(client)
            .build()
            .create(PornHubService::class.java)
    }

    private val fallbackDns: Dns by lazy {
        fun doh(url: String, vararg ips: String): Dns = DnsOverHttps.Builder()
            .client(OkHttpClient.Builder().build())
            .url(url.toHttpUrl())
            .bootstrapDnsHosts(ips.map { InetAddress.getByName(it) })
            .build()

        val cloudflare = doh("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1")
        val google = doh("https://dns.google/dns-query", "8.8.8.8", "8.8.4.4")
        object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                try {
                    cloudflare.lookup(hostname)
                } catch (first: Exception) {
                    try {
                        google.lookup(hostname)
                    } catch (second: Exception) {
                        throw UnknownHostException("DNS-over-HTTPS lookup failed for $hostname").apply {
                            initCause(second)
                        }
                    }
                }
        }
    }

    companion object {
        private const val COOKIE_KEY = "pornhub"
        private const val ONE_YEAR_MS = 365L * 24 * 60 * 60 * 1000

        fun get(): PornHubNetwork = SiteNetworkEntryPoint.get(applicationContext).pornHubNetwork()

        /** Saves the cookies the site's store holds right now (a no-op for anonymous visitors' gate values). */
        private fun persistFromJar() {
            val url = PornHubConstants.BASE_URL.toHttpUrlOrNull() ?: return
            PornHubAuth.refreshFrom(SiteCookieJar(COOKIE_KEY).loadForRequest(url))
        }
    }
}
