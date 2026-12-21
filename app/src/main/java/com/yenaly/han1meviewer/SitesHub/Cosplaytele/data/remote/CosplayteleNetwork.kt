package com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CosplayteleNetwork @Inject constructor(
) : SiteNetwork<CosplayteleService>(
    serviceClass = CosplayteleService::class.java,
    baseUrlProvider = { CosplayteleConstants.BASE_URL },
    cookieKey = "cosplaytele",
    cloudflareCookies = CloudflareSites.cosplaytele.cookies,
    cloudflareInterceptor = { CloudflareSites.cosplaytele.interceptor(it) },
    defaultStreamReferer = { CosplayteleConstants.STREAM_REFERER },
) {

    companion object {
        fun get(): CosplayteleNetwork = SiteNetworkEntryPoint.get(applicationContext).cosplayteleNetwork()
    }
}
