package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayboobsNetwork @Inject constructor(
) : SiteNetwork<CosplayboobsService>(
    serviceClass = CosplayboobsService::class.java,
    baseUrlProvider = { CosplayboobsConstants.BASE_URL },
    cookieKey = "cosplayboobs",
    cloudflareCookies = CloudflareSites.cosplayboobs.cookies,
    cloudflareInterceptor = { CloudflareSites.cosplayboobs.interceptor(it) },
    defaultStreamReferer = { CosplayboobsConstants.STREAM_REFERER },
) {

    companion object {
        fun get(): CosplayboobsNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayboobsNetwork()
    }
}
