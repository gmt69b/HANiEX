package com.yenaly.han1meviewer.SitesHub.Sxyprn.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnNetwork
import com.yenaly.han1meviewer.SitesHub.Sxyprn.data.remote.SxyprnRepo
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnHistoryRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnHomeRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnListRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnNavHost
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnSearchRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnSettingsRoute
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation.SxyprnVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object SxyprnDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.SXYPRN,
        displayName = "Sxyprn",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_sxyprn,
        descriptionRes = R.string.site_sxyprn_description,
        accentColor = Color(0xFF7E57C2),
        defaultUrls = listOf("https://sxyprn.com"),
        cloudflareFronted = true,
        downloadFolder = "Sxyprn",
        checkInKey = "sxyprn",
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        network: dagger.Lazy<SxyprnNetwork>,
        imageLoader: dagger.Lazy<SxyprnImageLoader>,
        repo: dagger.Lazy<SxyprnRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = SxyprnHomeRoute,
            videoRoute = { code, resume -> SxyprnVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> SxyprnSearchRoute(query = query) },
            navHost = { p ->
                SxyprnNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, SxyprnSearchRoute()),
                        ) + SxyprnConstants.POPULAR.map {
                            d.entry(it.title, R.drawable.baseline_grid_24, SxyprnListRoute(it.title, it.path))
                        },
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, SxyprnHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                val path = r.encodedPath
                val search = Regex("""^/([^/]+)\.html$""").find(path)?.groupValues?.get(1)
                if (search != null) {
                    SiteDeepLinkTarget.Search(java.net.URLDecoder.decode(search, "UTF-8").replace('-', ' '))
                } else {
                    SxyprnConstants.codeFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.sxyprn_settings_playback_title,
                summaryRes = R.string.sxyprn_settings_playback_summary,
                route = SxyprnSettingsRoute,
                resetDefaults = { SxyprnSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.sxyprn_home_sections,
                    R.string.sxyprn_troubleshooting,
                    R.string.sxyprn_reset_defaults,
                ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
                client = { network.get().sharedOkHttpClient },
                headers = { code -> mapOf("Referer" to network.get().streamRefererFor(code)) },
                resolveStream = { code ->
                    val detail = repo.get().detail(code).getOrThrow()
                    detail.sources.maxByOrNull { it.height }?.let {
                        SiteStream(it.url, it.label, detail.title, detail.coverUrl)
                    }
                },
            ),
        ),
    )
}
