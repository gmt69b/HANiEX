package com.yenaly.han1meviewer.SitesHub.PornHub.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubNetwork
import com.yenaly.han1meviewer.SitesHub.PornHub.data.remote.PornHubRepo
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubLibraryKind
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubAccountRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubCategoriesRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubPerformersRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubHomeRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubLibraryRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubNavHost
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubNotificationsRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubSearchRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubSettingsRoute
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation.PornHubVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object PornHubDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.PORNHUB,
        displayName = "Pornhub",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_pornhub,
        descriptionRes = R.string.site_pornhub_description,
        accentColor = Color(0xFFFF9000),
        defaultUrls = listOf("https://www.pornhub.com"),
        catalogKey = "pornhub",
        cloudflareFronted = false,
        downloadFolder = "Pornhub",
        checkInKey = "pornhub",
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        network: dagger.Lazy<PornHubNetwork>,
        imageLoader: dagger.Lazy<PornHubImageLoader>,
        repo: dagger.Lazy<PornHubRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = PornHubHomeRoute,
            videoRoute = { code, resume -> PornHubVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> PornHubSearchRoute(query = query) },
            navHost = { p ->
                PornHubNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, PornHubSearchRoute()),
                            d.entry(d.str(R.string.pornhub_categories), R.drawable.baseline_grid_24, PornHubCategoriesRoute),
                            d.entry(d.str(R.string.pornhub_pornstars), R.drawable.baseline_grid_24, PornHubPerformersRoute),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, PornHubHistoryRoute),
                            d.gatedEntry(
                                d.str(R.string.pornhub_liked_videos),
                                R.drawable.ic_baseline_thumb_up_alt_24,
                                PornHubLibraryRoute(PornHubLibraryKind.LIKED.name),
                                d.loggedIn,
                                PornHubAccountRoute,
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhub_favorites),
                                R.drawable.ic_baseline_favorite_24,
                                PornHubLibraryRoute(PornHubLibraryKind.FAVORITES.name),
                                d.loggedIn,
                                PornHubAccountRoute,
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhub_subscriptions),
                                R.drawable.ic_subscribtion,
                                PornHubLibraryRoute(PornHubLibraryKind.SUBSCRIPTIONS.name),
                                d.loggedIn,
                                PornHubAccountRoute,
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhub_notifications),
                                R.drawable.ic_video_notifications_24,
                                PornHubNotificationsRoute,
                                d.loggedIn,
                                PornHubAccountRoute,
                            ),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                when {
                    r.encodedPath.startsWith("/view_video") || r.encodedPath.startsWith("/embed/") ->
                        PornHubConstants.codeFromPath(r.encodedPath, r.keyword("viewkey"))
                            ?.let { SiteDeepLinkTarget.Video(it) }

                    r.encodedPath.startsWith("/video/search") ->
                        r.keyword("search")?.let { SiteDeepLinkTarget.Search(it) }

                    else -> null
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.pornhub_settings_playback_title,
                summaryRes = R.string.pornhub_settings_playback_summary,
                route = PornHubSettingsRoute,
                resetDefaults = { PornHubSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.pornhub_home_sections,
                    R.string.pornhub_troubleshooting,
                    R.string.pornhub_reset_defaults,
                ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
                client = { network.get().sharedOkHttpClient },
                headers = { code -> mapOf("Referer" to network.get().streamRefererFor(code)) },
                resolveStream = { code ->
                    val detail = repo.get().detail(code).getOrThrow()
                    // Prefer a progressive MP4 (HLS clips cannot be saved yet), best quality first.
                    val best = detail.sources.filter { !it.isHls }.maxByOrNull { it.height }
                        ?: detail.sources.maxByOrNull { it.height }
                    best?.let { SiteStream(it.url, it.label, detail.title, detail.coverUrl) }
                },
            ),
        ),
    )
}
