package com.yenaly.han1meviewer.SitesHub.PerverZija.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class PerverZijaNetwork @Inject constructor(
) : SiteNetwork<PerverZijaService>(
    serviceClass = PerverZijaService::class.java,
    baseUrlProvider = { PerverZijaConstants.BASE_URL },
    cookieKey = "perverzija",
    cloudflareCookies = CloudflareSites.perverZija.cookies,
    cloudflareInterceptor = { CloudflareSites.perverZija.interceptor(it) },
) {

    companion object {
        fun get(): PerverZijaNetwork = SiteNetworkEntryPoint.get(applicationContext).perverZijaNetwork()
    }
}
