package com.yenaly.han1meviewer.SitesHub.Coser.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CoserNetwork @Inject constructor(
) : SiteNetwork<CoserService>(
    serviceClass = CoserService::class.java,
    baseUrlProvider = { CoserConstants.BASE_URL },
    cookieKey = "coser",
    cloudflareCookies = CloudflareSites.coser.cookies,
    cloudflareInterceptor = { CloudflareSites.coser.interceptor(it) },
    defaultStreamReferer = { CoserConstants.STREAM_REFERER },
) {

    companion object {
        fun get(): CoserNetwork = SiteNetworkEntryPoint.get(applicationContext).coserNetwork()
    }
}
