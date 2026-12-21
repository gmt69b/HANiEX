package com.yenaly.han1meviewer.SitesHub.Thotvid.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class ThotvidNetwork @Inject constructor(
) : SiteNetwork<ThotvidService>(
    serviceClass = ThotvidService::class.java,
    baseUrlProvider = { ThotvidConstants.BASE_URL },
    cookieKey = "thotvid",
    cloudflareCookies = CloudflareSites.thotvid.cookies,
    cloudflareInterceptor = { CloudflareSites.thotvid.interceptor(it) },
) {

    companion object {
        fun get(): ThotvidNetwork = SiteNetworkEntryPoint.get(applicationContext).thotvidNetwork()
    }
}
