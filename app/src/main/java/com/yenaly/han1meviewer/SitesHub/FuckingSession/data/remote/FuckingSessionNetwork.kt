package com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class FuckingSessionNetwork @Inject constructor(
) : SiteNetwork<FuckingSessionService>(
    serviceClass = FuckingSessionService::class.java,
    baseUrlProvider = { FuckingSessionConstants.BASE_URL },
    cookieKey = "fuckingsession",
    cloudflareCookies = CloudflareSites.fuckingSession.cookies,
    cloudflareInterceptor = { CloudflareSites.fuckingSession.interceptor(it) },
) {

    companion object {
        fun get(): FuckingSessionNetwork = SiteNetworkEntryPoint.get(applicationContext).fuckingSessionNetwork()
    }
}
