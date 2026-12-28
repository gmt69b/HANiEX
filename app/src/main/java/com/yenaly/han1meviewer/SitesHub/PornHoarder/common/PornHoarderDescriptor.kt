package com.yenaly.han1meviewer.SitesHub.PornHoarder.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderNetwork
import com.yenaly.han1meviewer.SitesHub.PornHoarder.data.remote.PornHoarderRepo
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderAccountRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderAccountSettingsRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderHomeRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderListRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderTermsRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderNavHost
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderSearchRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderSettingsRoute
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation.PornHoarderVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object PornHoarderDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.PORNHOARDER,
        displayName = "PornHoarder",
        category = SiteCategory.VIDEO_PLATFORM,
        logoRes = R.drawable.s_switch_pornhoarder,
        descriptionRes = R.string.site_pornhoarder_description,
        accentColor = Color(0xFFE5097F),
        defaultUrls = listOf(
            "https://ww8.pornhoarder.org",
            "https://pornhoarder.st",
            "https://pornhoarder.gd",
            "https://pornhoarder.tv",
        ),
        cloudflareFronted = true,
        downloadFolder = "PornHoarder",
        checkInKey = "pornhoarder",
        supportsSubscriptions = true,
        // Bottom navigation tab is "My Subscriptions" like XHamster; browse pages live in
        // sections on that tab (the site's latest/trending/popular/random are home tabs).
        usesPagesTab = false,
        gridColumnsSetting = true,
    )

    fun create(
        network: dagger.Lazy<PornHoarderNetwork>,
        imageLoader: dagger.Lazy<PornHoarderImageLoader>,
        repo: dagger.Lazy<PornHoarderRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = PornHoarderHomeRoute,
            videoRoute = { code, resume -> PornHoarderVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> PornHoarderSearchRoute(query = query) },
            navHost = { p ->
                PornHoarderNavHost(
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
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, PornHoarderSearchRoute()),
                        ) + PornHoarderConstants.POPULAR.map {
                            val route = if (PornHoarderConstants.isTermsPath(it.path)) {
                                PornHoarderTermsRoute(it.title, it.path)
                            } else {
                                PornHoarderListRoute(it.title, it.path)
                            }
                            d.entry(it.title, R.drawable.baseline_grid_24, route)
                        },
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(
                            d.entry(d.str(R.string.watch_history), d.historyIcon, PornHoarderHistoryRoute),
                            // Gated routes show the shared login-lock screen when signed out
                            // (like XHamster's library), so always open the destination.
                            d.gatedEntry(
                                d.str(R.string.pornhoarder_watchlist),
                                R.drawable.ic_drawer_bookmark,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_watchlist), "/watchlist/"),
                                d.loggedIn,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_watchlist), "/watchlist/"),
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhoarder_favourite_videos),
                                R.drawable.ic_baseline_favorite_24,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_favourite_videos), "/favourite-videos/"),
                                d.loggedIn,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_favourite_videos), "/favourite-videos/"),
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhoarder_subscriptions),
                                R.drawable.ic_subscribtion,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_subscriptions), "/subscriptions/"),
                                d.loggedIn,
                                PornHoarderListRoute(d.str(R.string.pornhoarder_subscriptions), "/subscriptions/"),
                            ),
                            d.gatedEntry(
                                d.str(R.string.pornhoarder_account_settings),
                                R.drawable.ic_baseline_settings_24,
                                PornHoarderAccountSettingsRoute,
                                d.loggedIn,
                                PornHoarderAccountSettingsRoute,
                            ),
                            d.entry(d.str(R.string.pornhoarder_account_title), R.drawable.ic_baseline_person_24, PornHoarderAccountRoute),
                        ),
                    ),
                )
            },
            deepLink = { r ->
                val code = PornHoarderConstants.codeFromPath(r.url.encodedPath)
                when {
                    code != null -> SiteDeepLinkTarget.Video(code)

                    r.segments.isEmpty() || r.segments.firstOrNull() == "search" ->
                        (r.keyword("search") ?: r.keyword("s"))?.trim()?.takeIf { it.isNotEmpty() }
                            ?.let { SiteDeepLinkTarget.Search(it) }

                    else -> null
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.pornhoarder_settings_playback_title,
                summaryRes = R.string.pornhoarder_settings_playback_summary,
                route = PornHoarderSettingsRoute,
                resetDefaults = { PornHoarderSettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.pornhoarder_home_sections,
                    R.string.pornhoarder_troubleshooting,
                    R.string.pornhoarder_reset_defaults,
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
