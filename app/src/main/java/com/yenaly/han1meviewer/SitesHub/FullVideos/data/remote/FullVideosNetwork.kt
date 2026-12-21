package com.yenaly.han1meviewer.SitesHub.FullVideos.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class FullVideosNetwork @Inject constructor(
) : SiteNetwork<FullVideosService>(
    serviceClass = FullVideosService::class.java,
    baseUrlProvider = { FullVideosConstants.BASE_URL },
    cookieKey = "fullvideos",
    cloudflareCookies = CloudflareSites.fullVideos.cookies,
    cloudflareInterceptor = { CloudflareSites.fullVideos.interceptor(it) },
) {

    companion object {
        fun get(): FullVideosNetwork = SiteNetworkEntryPoint.get(applicationContext).fullVideosNetwork()
    }
}
