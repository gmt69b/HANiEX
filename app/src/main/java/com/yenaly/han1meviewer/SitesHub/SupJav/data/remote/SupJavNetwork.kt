package com.yenaly.han1meviewer.SitesHub.SupJav.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.SupJav.common.SupJavConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class SupJavNetwork @Inject constructor(
) : SiteNetwork<SupJavService>(
    serviceClass = SupJavService::class.java,
    baseUrlProvider = { SupJavConstants.BASE_URL },
    cookieKey = "supjav",
    cloudflareCookies = CloudflareSites.supJav.cookies,
    cloudflareInterceptor = { CloudflareSites.supJav.interceptor(it) },
) {

    companion object {
        fun get(): SupJavNetwork = SiteNetworkEntryPoint.get(applicationContext).supJavNetwork()
    }
}
