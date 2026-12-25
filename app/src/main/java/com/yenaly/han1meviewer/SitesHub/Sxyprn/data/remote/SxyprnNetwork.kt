package com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Sxyprn.common.SxyprnConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class SxyprnNetwork @Inject constructor(
) : SiteNetwork<SxyprnService>(
    serviceClass = SxyprnService::class.java,
    baseUrlProvider = { SxyprnConstants.BASE_URL },
    cookieKey = "sxyprn",
    cloudflareCookies = CloudflareSites.sxyprn.cookies,
    cloudflareInterceptor = { CloudflareSites.sxyprn.interceptor(it) },
) {

    companion object {
        fun get(): SxyprnNetwork = SiteNetworkEntryPoint.get(applicationContext).sxyprnNetwork()
    }
}
