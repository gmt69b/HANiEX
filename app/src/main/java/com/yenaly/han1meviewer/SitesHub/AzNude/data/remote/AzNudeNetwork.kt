package com.yenaly.han1meviewer.SitesHub.AzNude.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class AzNudeNetwork @Inject constructor(
) : SiteNetwork<AzNudeService>(
    serviceClass = AzNudeService::class.java,
    baseUrlProvider = { AzNudeConstants.BASE_URL },
    cookieKey = "aznude",
    cloudflareCookies = CloudflareSites.azNude.cookies,
    cloudflareInterceptor = { CloudflareSites.azNude.interceptor(it) },
) {

    companion object {
        fun get(): AzNudeNetwork = SiteNetworkEntryPoint.get(applicationContext).azNudeNetwork()
    }
}
