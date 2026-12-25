package com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote

import com.yenaly.han1meviewer.SitesHub.LatestLeaks.common.LatestLeaksConstants
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import com.yenaly.han1meviewer.util.site.SiteNetwork
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LatestLeaksNetwork @Inject constructor(
) : SiteNetwork<LatestLeaksService>(
    serviceClass = LatestLeaksService::class.java,
    baseUrlProvider = { LatestLeaksConstants.BASE_URL },
    cookieKey = "latestleaks",
    cloudflareCookies = CloudflareSites.latestLeaks.cookies,
    cloudflareInterceptor = { CloudflareSites.latestLeaks.interceptor(it) },
) {

    companion object {
        fun get(): LatestLeaksNetwork = SiteNetworkEntryPoint.get(applicationContext).latestLeaksNetwork()
    }
}
