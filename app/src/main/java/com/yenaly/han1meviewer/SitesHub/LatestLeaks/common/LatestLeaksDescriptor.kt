package com.yenaly.han1meviewer.SitesHub.LatestLeaks.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksNetwork
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.data.remote.LatestLeaksRepo
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksHistoryRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksHomeRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksListRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksNavHost
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksSearchRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksSettingsRoute
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation.LatestLeaksVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object LatestLeaksDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.LATESTLEAKS,
        displayName = "LatestLeaks",
        category = SiteCategory.CREATOR,
        logoRes = R.drawable.s_switch_latestleaks,
        descriptionRes = R.string.site_latestleaks_description,
        accentColor = Color(0xFFE53935),
        defaultUrls = listOf("https://latestleaks.co"),
        cloudflareFronted = true,
        downloadFolder = "LatestLeaks",
        checkInKey = "latestleaks",
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        network: dagger.Lazy<LatestLeaksNetwork>,
        imageLoader: dagger.Lazy<LatestLeaksImageLoader>,
        repo: dagger.Lazy<LatestLeaksRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = LatestLeaksHomeRoute,
            videoRoute = { code, resume -> LatestLeaksVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> LatestLeaksSearchRoute(query = query) },
            navHost = { p ->
                LatestLeaksNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, LatestLeaksSearchRoute()),
                        ) + LatestLeaksConstants.POPULAR.map {
                            d.entry(it.title, R.drawable.baseline_grid_24, LatestLeaksListRoute(it.title, it.path))
                        },
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, LatestLeaksHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                val segs = r.segments
                when {
                    segs.isEmpty() -> r.keyword("s")?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { SiteDeepLinkTarget.Search(it) }

                    segs.size == 1 -> LatestLeaksConstants.codeFromPath(r.url.encodedPath)
                        ?.let { SiteDeepLinkTarget.Video(it) }

                    else -> null
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.latestleaks_settings_playback_title,
                summaryRes = R.string.latestleaks_settings_playback_summary,
                route = LatestLeaksSettingsRoute,
                resetDefaults = { LatestLeaksSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.latestleaks_home_sections,
                    R.string.latestleaks_troubleshooting,
                    R.string.latestleaks_reset_defaults,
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
