package com.yenaly.han1meviewer.SitesHub.HornySimp.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class HornySimpNetwork @Inject constructor(
) : SiteNetwork<HornySimpService>(
    serviceClass = HornySimpService::class.java,
    baseUrlProvider = { HornySimpConstants.BASE_URL },
    cookieKey = "hornysimp",
    cloudflareCookies = CloudflareSites.hornySimp.cookies,
    cloudflareInterceptor = { CloudflareSites.hornySimp.interceptor(it) },
) {

    companion object {
        fun get(): HornySimpNetwork = SiteNetworkEntryPoint.get(applicationContext).hornySimpNetwork()
    }
}
