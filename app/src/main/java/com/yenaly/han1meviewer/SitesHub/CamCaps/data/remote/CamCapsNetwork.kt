package com.yenaly.han1meviewer.SitesHub.CamCaps.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CamCapsNetwork @Inject constructor(
) : SiteNetwork<CamCapsService>(
    serviceClass = CamCapsService::class.java,
    baseUrlProvider = { CamCapsConstants.BASE_URL },
    cookieKey = "camcaps",
    cloudflareCookies = CloudflareSites.camCaps.cookies,
    cloudflareInterceptor = { CloudflareSites.camCaps.interceptor(it) },
) {

    companion object {
        fun get(): CamCapsNetwork = SiteNetworkEntryPoint.get(applicationContext).camCapsNetwork()
    }
}
