package com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote

import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.site.SiteNetwork
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PornHoarderNetwork @Inject constructor() : SiteNetwork<PornHoarderService>(
    serviceClass = PornHoarderService::class.java,
    baseUrlProvider = { PornHoarderConstants.BASE_URL },
    cookieKey = "pornHoarder",
) {

    companion object {
        fun get(): PornHoarderNetwork = SiteNetworkEntryPoint.get(applicationContext).pornHoarderNetwork()
    }
}
