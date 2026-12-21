package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayPornTubeNetwork @Inject constructor(
) : SiteNetwork<CosplayPornTubeService>(
    serviceClass = CosplayPornTubeService::class.java,
    baseUrlProvider = { CosplayPornTubeConstants.BASE_URL },
    cookieKey = "cosplayporntube",
    cloudflareCookies = CloudflareSites.cosplayPornTube.cookies,
    cloudflareInterceptor = { CloudflareSites.cosplayPornTube.interceptor(it) },
) {

    companion object {
        fun get(): CosplayPornTubeNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayPornTubeNetwork()
    }
}
