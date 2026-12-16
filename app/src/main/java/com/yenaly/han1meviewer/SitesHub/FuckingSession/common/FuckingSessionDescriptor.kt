package com.yenaly.han1meviewer.SitesHub.FuckingSession.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionHistoryRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionHomeRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionListRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionNavHost
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionSearchRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionSettingsRoute
import com.yenaly.han1meviewer.SitesHub.FuckingSession.ui.navigation.FuckingSessionVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object FuckingSessionDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.FUCKINGSESSION,
        displayName = "FuckingSession",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_fuckingsession,
        descriptionRes = R.string.site_fuckingsession_description,
        accentColor = Color(0xFFFF5A36),
        defaultUrls = listOf("https://fuckingsession.com"),
        trailingSlash = false,
        cloudflareFronted = true,
        downloadFolder = "FuckingSession",
        checkInKey = "fuckingsession",
        downloadGroupName = "FuckingSession",
        playlistLongPress = true,
        playerSettings = true,
        gridColumnsSetting = true,
        cardDetailSetting = true,
        imageSetting = true,
        imageCardSetting = false,
        shortsCardSetting = false,
        supportsSubscriptions = true,
        usesPagesTab = false,
    )

    fun create(
        imageLoader: dagger.Lazy<FuckingSessionImageLoader>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = FuckingSessionHomeRoute,
            videoRoute = { videoCode, resumePosition -> FuckingSessionVideoRoute(videoCode = videoCode, resumePosition = resumePosition) },
            searchRoute = { query -> FuckingSessionSearchRoute(query = query) },
            navHost = { p ->
                FuckingSessionNavHost(
                    activity = p.activity,
                    navigator = p.navigator,
                    navigationState = p.navigationState,
                    onDestinationChanged = p.onDestinationChanged,
                )
            },
            drawerSections = { d ->
                val home = d.home
                val checkIn = d.checkIn
                val browse = d.browseTitle
                val library = d.libraryTitle
                val account = d.accountTitle
                val loggedIn = d.loggedIn
                val context = d.context
                val history = d.historyIcon
                fun str(res: Int) = d.str(res)
                fun entry(title: String, icon: Int, route: androidx.navigation3.runtime.NavKey) = d.entry(title, icon, route)
        listOf(
            SiteDrawerSection(
                browse,
                listOf(
                    home,
                    checkIn,
                    entry(str(R.string.search), R.drawable.ic_baseline_search_24, FuckingSessionSearchRoute()),
                    entry("HD Porn", R.drawable.baseline_grid_24, FuckingSessionListRoute("HD Porn", "/category/hd-porn")),
                    entry("Anal", R.drawable.baseline_grid_24, FuckingSessionListRoute("Anal", "/category/anal")),
                    entry("MILF", R.drawable.baseline_grid_24, FuckingSessionListRoute("MILF", "/category/milf")),
                    entry("Asian Uncensored", R.drawable.baseline_grid_24, FuckingSessionListRoute("Asian Uncensored", "/category/asian-uncensored")),
                ),
            ),
            SiteDrawerSection(
                library,
                listOf(entry(str(R.string.watch_history), history, FuckingSessionHistoryRoute)),
            ),
        )
            },
            deepLink = { r ->
                val url = r.url
                val segs = r.segments
                val path = r.encodedPath
                when {
                segs.isEmpty() -> r.keyword("s")?.let { SiteDeepLinkTarget.Search(it) }
                else -> FuckingSessionConstants.codeFromUrl(url.toString())?.let { SiteDeepLinkTarget.Video(it) }
            }
            },
            rebuildNetwork = { FuckingSessionNetwork.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.fuckingsession_settings_playback_title,
                summaryRes = R.string.fuckingsession_settings_playback_summary,
                route = FuckingSessionSettingsRoute,
                resetDefaults = { com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
        R.string.fuckingsession_default_server,
        R.string.fuckingsession_home_sections, R.string.fuckingsession_troubleshooting,
        R.string.fuckingsession_reset_defaults,
    ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
client = { FuckingSessionNetwork.get().sharedOkHttpClient },
headers = { code ->
                val referer = com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionNetwork.get()
                    .streamRefererFor(code)
                mapOf("Referer" to referer)

},
resolveStream = resolve@{ code ->
                val detail = com.yenaly.han1meviewer.SitesHub.FuckingSession.data.remote.FuckingSessionRepo.instance()
                    .detail(code).getOrThrow()
                val source = detail.sources.maxByOrNull { it.height } ?: return@resolve null
                SiteStream(source.url, source.label, detail.title, detail.coverUrl)

},
            ),
        ),
    )
}
