package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BlinkgirlNetwork @Inject constructor(
) : SiteNetwork<BlinkgirlService>(
    serviceClass = BlinkgirlService::class.java,
    baseUrlProvider = { BlinkgirlConstants.BASE_URL },
    cookieKey = "blinkgirl",
    cloudflareCookies = CloudflareSites.blinkgirl.cookies,
    cloudflareInterceptor = { CloudflareSites.blinkgirl.interceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BlinkgirlConstants.REFERER,
        "Origin" to BlinkgirlConstants.BASE_URL,
        "Accept" to "*/*",
    )

    companion object {
        fun get(): BlinkgirlNetwork = SiteNetworkEntryPoint.get(applicationContext).blinkgirlNetwork()
    }
}
