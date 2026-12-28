package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import com.yenaly.han1meviewer.util.site.SiteCookieJar
import com.yenaly.han1meviewer.util.site.SiteNetwork
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PornHoarderNetwork @Inject constructor() : SiteNetwork<PornHoarderService>(
    serviceClass = PornHoarderService::class.java,
    baseUrlProvider = { PornHoarderConstants.BASE_URL },
    cookieKey = "pornHoarder",
    cloudflareCookies = CloudflareSites.pornHoarder.cookies,
    cloudflareInterceptor = { CloudflareSites.pornHoarder.interceptor(it) },
    // Every response may rotate the session cookies; save them right away so the account
    // survives restarts and rotated tokens.
    onCookiesSaved = { PornHoarderAuth.persistFromJar() },
) {

    companion object {
        fun get(): PornHoarderNetwork = SiteNetworkEntryPoint.get(applicationContext).pornHoarderNetwork()

        private const val COOKIE_KEY = "pornHoarder"
    }

    /**
     * Restores the saved account header into the in-memory cookie jar. The jar is process-local,
     * so after a restart this is what makes the saved session usable again. It only adds missing
     * cookies and never overwrites values the site has already refreshed.
     */
    fun ensureCookies() {
        val url = PornHoarderConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val domain = url.host.removePrefix("www.")
        val jar = SiteCookieJar(COOKIE_KEY, CloudflareSites.pornHoarder.cookies)
        val known = jar.loadForRequest(url).mapTo(HashSet()) { it.name }
        val toSave = PornHoarderAuth.savedCookies(domain).filter { it.name !in known }
        if (toSave.isNotEmpty()) jar.saveFromResponse(url, toSave)
    }

    /**
     * Copies the WebView's PornHoarder cookies into the site's cookie store. Used right after a
     * sign-in and after a browser warm-up, when the WebView holds the freshest session.
     *
     * With [preferBrowser] the WebView values replace the stored ones; without it they only fill
     * in what the store lacks, which is what happens at app start (the saved copy may be newer
     * than the WebView's, which can drop its session cookies when the process died).
     */
    fun applyBrowserCookies(preferBrowser: Boolean = true) {
        val url = PornHoarderConstants.BASE_URL.toHttpUrlOrNull() ?: return
        val domain = url.host.removePrefix("www.")
        val fromBrowser = PornHoarderAuth.webViewCookies(domain)
        if (fromBrowser.isNotEmpty()) {
            // The jar needs the Cloudflare store so a WebView cf_clearance is forwarded there too.
            val jar = SiteCookieJar(COOKIE_KEY, CloudflareSites.pornHoarder.cookies)
            val inStore = jar.loadForRequest(url)
            val toSave = if (preferBrowser) {
                fromBrowser
            } else {
                val known = inStore.mapTo(HashSet()) { it.name }
                fromBrowser.filter { it.name !in known }
            }
            if (toSave.isNotEmpty()) jar.saveFromResponse(url, toSave)
        }
        ensureCookies()
        PornHoarderAuth.persistFromJar()
    }
}
