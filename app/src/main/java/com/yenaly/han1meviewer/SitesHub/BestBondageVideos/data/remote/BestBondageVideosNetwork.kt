package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BestBondageVideosNetwork @Inject constructor(
) : SiteNetwork<BestBondageVideosService>(
    serviceClass = BestBondageVideosService::class.java,
    baseUrlProvider = { BestBondageVideosConstants.BASE_URL },
    cookieKey = "bestbondagevideos",
    cloudflareCookies = CloudflareSites.bestBondageVideos.cookies,
    cloudflareInterceptor = { CloudflareSites.bestBondageVideos.interceptor(it) },
) {

    companion object {
        fun get(): BestBondageVideosNetwork = SiteNetworkEntryPoint.get(applicationContext).bestBondageVideosNetwork()
    }
}
