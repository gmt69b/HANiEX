package com.yenaly.han1meviewer.SitesHub.PimpBunny.common

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyNetwork
import com.yenaly.han1meviewer.SitesHub.PimpBunny.data.remote.PimpBunnyRepo
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyAccountRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyEntityRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyHistoryRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyHomeRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyListRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyNavHost
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnySearchRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnySettingsRoute
import com.yenaly.han1meviewer.SitesHub.PimpBunny.ui.navigation.PimpBunnyVideoRoute
import com.yenaly.han1meviewer.sites.SiteBehavior
import com.yenaly.han1meviewer.sites.SiteDeepLinkTarget
import com.yenaly.han1meviewer.sites.SiteDescriptor
import com.yenaly.han1meviewer.sites.SiteDownloadBehavior
import com.yenaly.han1meviewer.sites.SiteHistoryStore
import com.yenaly.han1meviewer.sites.SiteSettingsBehavior
import com.yenaly.han1meviewer.sites.SiteStream
import com.yenaly.han1meviewer.ui.component.SiteCategory
import com.yenaly.han1meviewer.ui.screen.main.SiteDrawerSection

object PimpBunnyDescriptor {

    val descriptor = SiteDescriptor(
        siteType = SiteType.PIMPBUNNY,
        displayName = "PimpBunny",
        category = SiteCategory.CREATOR,
        logoRes = R.drawable.s_switch_pimpbunny,
        descriptionRes = R.string.site_pimpbunny_description,
        accentColor = Color(0xFFEC407A),
        defaultUrls = listOf("https://pimpbunny.com"),
        cloudflareFronted = false,
        downloadFolder = "PimpBunny",
        checkInKey = "pimpbunny",
        supportsSubscriptions = true,
        usesPagesTab = true,
    )

    fun create(
        network: dagger.Lazy<PimpBunnyNetwork>,
        imageLoader: dagger.Lazy<PimpBunnyImageLoader>,
        repo: dagger.Lazy<PimpBunnyRepo>,
        history: SiteHistoryStore,
    ): SiteDescriptor = descriptor.copy(
        behavior = SiteBehavior(
            homeRoute = PimpBunnyHomeRoute,
            videoRoute = { code, resume -> PimpBunnyVideoRoute(videoCode = code, resumePosition = resume) },
            searchRoute = { query -> PimpBunnySearchRoute(query = query) },
            navHost = { p ->
                PimpBunnyNavHost(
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
                            d.entry(d.str(R.string.pimpbunny_account), R.drawable.baseline_grid_24, PimpBunnyAccountRoute),
                            d.entry(d.str(R.string.search), R.drawable.ic_baseline_search_24, PimpBunnySearchRoute()),
                            d.entry(d.str(R.string.pimpbunny_models), R.drawable.baseline_grid_24, PimpBunnyEntityRoute("MODELS")),
                            d.entry(d.str(R.string.pimpbunny_categories), R.drawable.baseline_grid_24, PimpBunnyEntityRoute("CATEGORIES")),
                            d.entry("Most Viewed", R.drawable.baseline_grid_24, PimpBunnyListRoute("Most Viewed", "/videos/?sort_by=video_viewed")),
                            d.entry("Best Rated", R.drawable.baseline_grid_24, PimpBunnyListRoute("Best Rated", "/videos/?sort_by=rating")),
                        ),
                    ),
                    SiteDrawerSection(
                        d.libraryTitle,
                        listOf(d.entry(d.str(R.string.watch_history), d.historyIcon, PimpBunnyHistoryRoute)),
                    ),
                )
            },
            deepLink = { r ->
                val path = r.encodedPath
                val search = Regex("""^/search/([^/]+)/?$""").find(path)?.groupValues?.get(1)
                if (search != null) {
                    SiteDeepLinkTarget.Search(java.net.URLDecoder.decode(search.replace("+", "%2B"), "UTF-8"))
                } else {
                    PimpBunnyConstants.codeFromPath(path)?.let { SiteDeepLinkTarget.Video(it) }
                }
            },
            rebuildNetwork = { network.get().rebuildNetwork() },
            imageLoader = { context -> imageLoader.get().get(context) },
            settings = SiteSettingsBehavior(
                titleRes = R.string.pimpbunny_settings_playback_title,
                summaryRes = R.string.pimpbunny_settings_playback_summary,
                route = PimpBunnySettingsRoute,
                resetDefaults = { PimpBunnySettings.resetToDefaults() },
                searchEntryRes = intArrayOf(
                    R.string.pimpbunny_home_sections,
                    R.string.pimpbunny_troubleshooting,
                    R.string.pimpbunny_reset_defaults,
                ),
            ),
            history = history,
            downloads = SiteDownloadBehavior(
                client = { network.get().sharedOkHttpClient },
                headers = { code -> mapOf("Referer" to network.get().streamRefererFor(code)) },
                resolveStream = { code ->
                    val detail = repo.get().detail(code).getOrThrow()
                    (detail.sources.firstOrNull { it.isDefault }
                        ?: detail.sources.maxByOrNull { it.height })?.let {
                        SiteStream(it.url, it.label, detail.title, detail.coverUrl)
                    }
                },
            ),
        ),
    )
}
