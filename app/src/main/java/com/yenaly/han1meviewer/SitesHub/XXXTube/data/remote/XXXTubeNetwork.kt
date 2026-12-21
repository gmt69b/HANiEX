package com.yenaly.han1meviewer.SitesHub.XXXTube.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class XXXTubeNetwork @Inject constructor(
) : SiteNetwork<XXXTubeService>(
    serviceClass = XXXTubeService::class.java,
    baseUrlProvider = { XXXTubeConstants.BASE_URL },
    cookieKey = "xxxtube",
    cloudflareCookies = CloudflareSites.xxxTube.cookies,
    cloudflareInterceptor = { CloudflareSites.xxxTube.interceptor(it) },
) {

    companion object {
        fun get(): XXXTubeNetwork = SiteNetworkEntryPoint.get(applicationContext).xXXTubeNetwork()
    }
}
