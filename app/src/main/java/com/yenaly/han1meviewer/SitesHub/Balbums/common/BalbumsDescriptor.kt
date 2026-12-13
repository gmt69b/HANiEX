package com.yenaly.han1meviewer.SitesHub.Balbums.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsNetwork
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsRepo
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsHomeRoute
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsNavHost
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsAlbumRoute
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsFileRoute
import com.yenaly.han1meviewer.SitesHub.Balbums.ui.navigation.BalbumsSearchRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object BalbumsDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.BALBUMS,
        displayName = "Balbums",
        category = SiteCategory.GALLERY_COSPLAY,
        logoRes = R.drawable.s_switch_balbums,
        descriptionRes = R.string.site_balbums_description,
        accentColor = Color(0xFF39FF14),
        defaultUrls = listOf("https://balbums.st"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "Balbums",
        checkInKey = "balbums",
        downloadGroupName = "Balbums",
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
        imageLoader: dagger.Lazy<BalbumsImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = BalbumsHomeRoute,
            videoRoute = { videoCode, _ ->
                if (BalbumsConstants.isFileCode(videoCode)) BalbumsFileRoute(videoCode = videoCode)
                else BalbumsAlbumRoute(videoCode = videoCode)
            },
            searchRoute = { query -> BalbumsSearchRoute(query = query) },
            navHost = { p ->
                BalbumsNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, BalbumsSearchRoute()),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, BalbumsHistoryRoute),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                when {
                    r.segments.isEmpty() -> r.keyword("search")?.let { SiteDeepLinkTarget.Search(it) }
                    r.segments.size == 2 ->
                        BalbumsConstants.codeFromPath(r.encodedPath)?.let { SiteDeepLinkTarget.Video(it) }
                    else -> null
                }
            },
            rebuildNetwork = { BalbumsNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            history = history,
            downloads = SiteDownloadBehavior(
                client = { BalbumsNetwork.get().streamClient },
                headers = { _ -> BalbumsNetwork.get().mediaHeaders() },
                resolveStream = { rawCode ->
                    BalbumsRepo.instance().streamFor(rawCode)?.let { media ->
                        SiteStream(
                            url = media.url,
                            quality = "default",
                            title = media.name,
                            coverUrl = media.posterUrl,
                        )
                    }
                },
            ),
        ),
    )
}
