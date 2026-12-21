package com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class JavGuruNetwork @Inject constructor(
) : SiteNetwork<JavGuruService>(
    serviceClass = JavGuruService::class.java,
    baseUrlProvider = { JavGuruConstants.BASE_URL },
    cookieKey = "javguru",
    cloudflareCookies = CloudflareSites.javGuru.cookies,
    cloudflareInterceptor = { CloudflareSites.javGuru.interceptor(it) },
    defaultHeaders = mapOf(
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
        "Accept-Language" to "en-US,en;q=0.9",
    ),
) {

    companion object {
        fun get(): JavGuruNetwork = SiteNetworkEntryPoint.get(applicationContext).javGuruNetwork()
    }
}
