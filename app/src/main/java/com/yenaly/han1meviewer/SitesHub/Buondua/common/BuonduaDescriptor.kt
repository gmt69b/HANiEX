package com.yenaly.han1meviewer.SitesHub.Buondua.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Buondua.data.remote.BuonduaNetwork
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaHomeRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaNavHost
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaAlbumRoute
import com.yenaly.han1meviewer.SitesHub.Buondua.ui.navigation.BuonduaSearchRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object BuonduaDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.BUONDUA,
        displayName = "Buondua",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_buondua,
        descriptionRes = R.string.site_buondua_description,
        accentColor = Color(0xFFFFB300),
        defaultUrls = listOf("https://buondua.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Buondua",
        checkInKey = "buondua",
        downloadGroupName = "Buondua",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = false,
        imageSetting = true,
        imageCardSetting = true,
        shortsCardSetting = false,
        supportsSubscriptions = false,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<BuonduaImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = BuonduaHomeRoute,
            videoRoute = { videoCode, _ -> BuonduaAlbumRoute(videoCode = videoCode) },
            searchRoute = { query -> BuonduaSearchRoute(query = query) },
            navHost = { p ->
                BuonduaNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                listOf(
                    SiteDrawerSection(
                        d.browseTitle,
                        listOf(
                            d.home,
                            d.checkIn,
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, BuonduaSearchRoute()),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, BuonduaHistoryRoute),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                when {
                    r.segments.isEmpty() -> r.keyword("search")?.let { SiteDeepLinkTarget.Search(it) }
                    r.segments.size == 1 ->
                        BuonduaConstants.albumCodeFromUrl(r.url.toString())?.let { SiteDeepLinkTarget.Video(it) }
                    else -> null
                }
            },
            rebuildNetwork = { BuonduaNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            history = history,
            downloads = SiteDownloadBehavior(
                client = { BuonduaNetwork.get().streamClient },
                headers = { _ -> BuonduaNetwork.get().mediaHeaders() },
            ),
        ),
    )
}
