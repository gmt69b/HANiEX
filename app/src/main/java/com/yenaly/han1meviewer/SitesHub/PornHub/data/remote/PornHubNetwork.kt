package com.yenaly.han1meviewer.SitesHub.PornHub.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubSettings
import com.yenaly.han1meviewer.util.site.SiteCookieJar
import com.yenaly.han1meviewer.util.site.SiteNetwork
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Singleton
class PornHubNetwork @Inject constructor() : SiteNetwork<PornHubService>(
    serviceClass = PornHubService::class.java,
    baseUrlProvider = { PornHubConstants.BASE_URL },
    cookieKey = COOKIE_KEY,
) {

    /**
     * Writes the age-gate cookie (and the chosen Hottest region, if any) into the site's cookie
     * store. The store is shared by [COOKIE_KEY], so a second [SiteCookieJar] on the same key
     * writes into the one the client reads from. Cheap to call before every request, and it
     * re-seeds after `clearCookies()`.
     */
    fun ensureCookies() {
        val url = PornHubConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val domain = url.host.removePrefix("www.")
        val expires = System.currentTimeMillis() + ONE_YEAR_MS
        fun cookie(name: String, value: String) = Cookie.Builder()
            .name(name).value(value).domain(domain).path("/").expiresAt(expires).build()
        val cookies = mutableListOf(cookie(PornHubConstants.AGE_COOKIE, "1"))
        PornHubSettings.country.takeIf { it.isNotBlank() }
            ?.let { cookies += cookie(COUNTRY_COOKIE, it) }
        SiteCookieJar(COOKIE_KEY).saveFromResponse(url, cookies)
    }

    /** Changes the Hottest region; resets the cookie store so "Auto" really means automatic. */
    fun applyCountry(code: String) {
        PornHubSettings.country = code
        clearCookies()
    }

    companion object {
        private const val COOKIE_KEY = "pornhub"
        private const val COUNTRY_COOKIE = "overwriteCCVal"
        private const val ONE_YEAR_MS = 365L * 24 * 60 * 60 * 1000

        fun get(): PornHubNetwork = SiteNetworkEntryPoint.get(applicationContext).pornHubNetwork()
    }
}
