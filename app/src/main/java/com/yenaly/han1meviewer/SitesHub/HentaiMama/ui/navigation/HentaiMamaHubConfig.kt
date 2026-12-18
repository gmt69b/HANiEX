package com.yenaly.han1meviewer.SitesHub.HentaiMama.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaLibraryTab
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaAuth
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.gated
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun hentaiMamaHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val hmAuth by HentaiMamaAuth.instance().state.collectAsState()
    val loggedIn = hmAuth.loggedIn
    val onLogin = { navigator.navigateSafely(HentaiMamaAccountRoute) }
    fun library(tab: HentaiMamaLibraryTab) =
        { navigator.navigateSafely(HentaiMamaLibraryRoute(tab.name)) }
    return standardSiteHubConfig(
        site = SiteType.HENTAIMAMA,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                title = null,
                entries = listOf(
                    SiteHubEntry(
                        key = "recent_episodes",
                        title = stringResource(R.string.drawer_recent_episodes),
                        subtitle = stringResource(R.string.hm_recent_episodes_subtitle),
                        icon = Icons.Filled.VideoLibrary,
                        onClick = { navigator.navigateSafely(HentaiMamaRecentEpisodesRoute) },
                    ),
                    SiteHubEntry(
                        key = "upcoming",
                        title = stringResource(R.string.drawer_upcoming),
                        subtitle = stringResource(R.string.hm_upcoming_subtitle),
                        icon = Icons.Filled.CalendarMonth,
                        onClick = { navigator.navigateSafely(HentaiMamaUpcomingRoute) },
                    ),
                ),
            ),
            SiteHubSection(
                title = null,
                entries = listOf(
                    SiteHubEntry(
                        key = "fav_series",
                        title = stringResource(R.string.hm_acc_fav_series),
                        icon = Icons.Filled.Favorite,
                        onClick = library(HentaiMamaLibraryTab.SERIES),
                    ).gated(loggedIn, onLogin),
                    SiteHubEntry(
                        key = "fav_episodes",
                        title = stringResource(R.string.hm_acc_fav_episodes),
                        icon = Icons.Filled.VideoLibrary,
                        onClick = library(HentaiMamaLibraryTab.EPISODES),
                    ).gated(loggedIn, onLogin),
                    SiteHubEntry(
                        key = "cloud_history",
                        title = stringResource(R.string.hm_acc_cloud_history),
                        icon = Icons.Filled.Cloud,
                        onClick = library(HentaiMamaLibraryTab.HISTORY),
                    ).gated(loggedIn, onLogin),
                ),
            ),
        ),
        siteLibraryEntries = listOf(
            SiteHubEntry(
                key = "playlists",
                title = stringResource(R.string.hm_playlists_title),
                subtitle = stringResource(R.string.hm_playlists_subtitle),
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                onClick = { navigator.navigateSafely(HentaiMamaPlaylistsRoute) },
            ),
            SiteHubEntry(
                key = "history",
                title = stringResource(R.string.hm_history_title),
                subtitle = stringResource(R.string.hm_history_subtitle),
                icon = Icons.Filled.History,
                onClick = { navigator.navigateSafely(HentaiMamaHistoryRoute) },
            ),
        ),
        profileExtraQuickActions = listOf(
            SiteHubEntry(
                key = "account",
                title = stringResource(R.string.hm_acc_title),
                subtitle = stringResource(R.string.login_status_tap_account),
                icon = Icons.Filled.AccountCircle,
                onClick = { navigator.navigateSafely(HentaiMamaAccountRoute) },
            ),
        ),
    )
}
