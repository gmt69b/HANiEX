package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote

import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common.XXXParodyHDConstants
import com.yenaly.han1meviewer.di.SiteNetworkEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.site.SiteNetwork
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XXXParodyHDNetwork @Inject constructor() : SiteNetwork<XXXParodyHDService>(
    serviceClass = XXXParodyHDService::class.java,
    baseUrlProvider = { XXXParodyHDConstants.BASE_URL },
    cookieKey = "xxxParodyHd",
) {

    companion object {
        fun get(): XXXParodyHDNetwork = SiteNetworkEntryPoint.get(applicationContext).xxxParodyHdNetwork()
    }
}
