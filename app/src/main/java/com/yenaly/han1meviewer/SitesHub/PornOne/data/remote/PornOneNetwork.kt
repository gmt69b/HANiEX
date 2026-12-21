package com.yenaly.han1meviewer.SitesHub.PornOne.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class PornOneNetwork @Inject constructor(
) : SiteNetwork<PornOneService>(
    serviceClass = PornOneService::class.java,
    baseUrlProvider = { PornOneConstants.BASE_URL },
    cookieKey = "pornone",
    cloudflareCookies = CloudflareSites.pornOne.cookies,
    cloudflareInterceptor = { CloudflareSites.pornOne.interceptor(it) },
    defaultHeaders = mapOf(
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
        "Referer" to "https://pornone.com/",
    ),
) {

    companion object {
        fun get(): PornOneNetwork = SiteNetworkEntryPoint.get(applicationContext).pornOneNetwork()
    }
}
