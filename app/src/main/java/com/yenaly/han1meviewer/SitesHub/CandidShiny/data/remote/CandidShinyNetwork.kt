package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class CandidShinyNetwork @Inject constructor(
) : SiteNetwork<CandidShinyService>(
    serviceClass = CandidShinyService::class.java,
    baseUrlProvider = { CandidShinyConstants.BASE_URL },
    cookieKey = "candidshiny",
    cloudflareCookies = CloudflareSites.candidShiny.cookies,
    cloudflareInterceptor = { CloudflareSites.candidShiny.interceptor(it) },
) {

    companion object {
        fun get(): CandidShinyNetwork = SiteNetworkEntryPoint.get(applicationContext).candidShinyNetwork()
    }
}
