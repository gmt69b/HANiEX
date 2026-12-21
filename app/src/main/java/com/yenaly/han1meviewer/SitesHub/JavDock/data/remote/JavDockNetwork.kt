package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import com.yenaly.han1meviewer.util.cloudflare.CloudflareSites
import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext

import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.util.site.SiteNetwork

@Singleton
class JavDockNetwork @Inject constructor(
) : SiteNetwork<JavDockService>(
    serviceClass = JavDockService::class.java,
    baseUrlProvider = { JavDockConstants.BASE_URL },
    cookieKey = "javdock",
    cloudflareCookies = CloudflareSites.javDock.cookies,
    cloudflareInterceptor = { CloudflareSites.javDock.interceptor(it) },
    defaultStreamReferer = { JavDockConstants.PLAYER_ORIGIN + "/" },
) {

    companion object {
        fun get(): JavDockNetwork = SiteNetworkEntryPoint.get(applicationContext).javDockNetwork()
    }
}
