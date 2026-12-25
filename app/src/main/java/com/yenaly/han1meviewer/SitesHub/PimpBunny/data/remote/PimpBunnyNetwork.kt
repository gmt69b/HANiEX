package com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote

import com.yenaly.han1meviewer.SitesHub.PimpBunny.common.PimpBunnyConstants
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.site.SiteNetwork
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PimpBunnyNetwork @Inject constructor(
) : SiteNetwork<PimpBunnyService>(
    serviceClass = PimpBunnyService::class.java,
    baseUrlProvider = { PimpBunnyConstants.BASE_URL },
    cookieKey = "pimpbunny",
    extraInterceptors = listOf(BunnyShieldInterceptor()),
    networkInterceptors = listOf(PimpBunnyCookieInterceptor),
) {

    companion object {
        fun get(): PimpBunnyNetwork = SiteNetworkEntryPoint.get(applicationContext).pimpBunnyNetwork()
    }
}
