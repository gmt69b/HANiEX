package com.yenaly.han1meviewer.SitesHub.Buondua.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class BuonduaNetwork @Inject constructor(
) : SiteNetwork<BuonduaService>(
    serviceClass = BuonduaService::class.java,
    baseUrlProvider = { BuonduaConstants.BASE_URL },
    cookieKey = "buondua",
    cloudflareCookies = CloudflareSites.buondua.cookies,
    cloudflareInterceptor = { CloudflareSites.buondua.interceptor(it) },
) {

    fun mediaHeaders(): Map<String, String> = mapOf(
        "Referer" to BuonduaConstants.REFERER,
        "Origin" to BuonduaConstants.BASE_URL,
        "Accept" to "*/*",
    )

    companion object {
        fun get(): BuonduaNetwork = SiteNetworkEntryPoint.get(applicationContext).buonduaNetwork()
    }
}
