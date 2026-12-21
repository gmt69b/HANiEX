package com.yenaly.han1meviewer.SitesHub.JavMost.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class JavMostNetwork @Inject constructor(
) : SiteNetwork<JavMostService>(
    serviceClass = JavMostService::class.java,
    baseUrlProvider = { JavMostConstants.BASE_URL },
    cookieKey = "javmost",
    cloudflareCookies = CloudflareSites.javMost.cookies,
    cloudflareInterceptor = { CloudflareSites.javMost.interceptor(it) },
) {

    companion object {
        fun get(): JavMostNetwork = SiteNetworkEntryPoint.get(applicationContext).javMostNetwork()
    }
}
