package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDNetwork
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.data.remote.XXXParodyHDRepo
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDHistoryRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDHomeRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDListRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDTermsRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDNavHost
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDSearchRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDSettingsRoute
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation.XXXParodyHDVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object XXXParodyHDDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.XXXPARODYHD,
        displayName = "XXXParodyHD",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_xxxparodyhd,
        descriptionRes = R.string.site_xxxparodyhd_description,
        accentColor = Color(0xFFE5097F),
        defaultUrls = listOf("https://xxxparodyhd.net"),
        cloudflareFronted = false,
        downloadFolder = "XXXParodyHD",
        checkInKey = "xxxparodyhd",
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        network: dagger.Lazy<XXXParodyHDNetwork>,
        imageLoader: dagger.Lazy<XXXParodyHDImageLoader>,
        repo: dagger.Lazy<XXXParodyHDRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = XXXParodyHDHomeRoute,
            videoRoute = { code, resume -> XXXParodyHDVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> XXXParodyHDSearchRoute(query = query) },
            navHost = { p ->
                XXXParodyHDNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, XXXParodyHDSearchRoute()),
                        ) + XXXParodyHDConstants.POPULAR.map {
                            val route = if (XXXParodyHDConstants.isTermsPath(it.path)) {
                                XXXParodyHDTermsRoute(it.title, it.path)
                            } else {
                                XXXParodyHDListRoute(it.title, it.path)
                            }
                            d.entry(it.title, R.drawable.baseline_grid_24, route)
                        },
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, XXXParodyHDHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                val segs = r.segments
                when {
                    segs.isEmpty() -> r.keyword("s")?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { SiteDeepLinkTarget.Search(it) }

                    segs.size == 1 -> XXXParodyHDConstants.codeFromPath(r.url.encodedPath)
                        ?.let { SiteDeepLinkTarget.Video(it) }

                    else -> null
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.xxxparodyhd_settings_playback_title,
                summaryRes = R.string.xxxparodyhd_settings_playback_summary,
                route = XXXParodyHDSettingsRoute,
                resetDefaults = { XXXParodyHDSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.xxxparodyhd_home_sections,
                    R.string.xxxparodyhd_troubleshooting,
                    R.string.xxxparodyhd_reset_defaults,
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
