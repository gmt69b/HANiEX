package com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubLibraryKind
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.gated
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun pornHubHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val loggedIn by PornHubAuth.loggedIn.collectAsStateWithLifecycle()
    val signIn = { navigator.navigateSafely(PornHubAccountRoute) }
    return standardSiteHubConfig(
        site = SiteType.PORNHUB,
        navigator = navigator,
        activity = activity,
        siteLibraryEntries = listOf(
            SiteHubEntry(
                key = "history",
                title = stringResource(R.string.pornhub_history_title),
                subtitle = stringResource(R.string.pornhub_history_summary),
                icon = Icons.Filled.History,
                onClick = { navigator.navigateSafely(PornHubHistoryRoute) },
            ),
            SiteHubEntry(
                key = "liked",
                title = stringResource(R.string.pornhub_liked_videos),
                subtitle = stringResource(R.string.pornhub_liked_videos_summary),
                icon = Icons.Filled.ThumbUp,
                onClick = {
                    navigator.navigateSafely(PornHubLibraryRoute(PornHubLibraryKind.LIKED.name))
                },
            ).gated(loggedIn, signIn),
            SiteHubEntry(
                key = "favorites",
                title = stringResource(R.string.pornhub_favorites),
                subtitle = stringResource(R.string.pornhub_favorites_summary),
                icon = Icons.Filled.Favorite,
                onClick = {
                    navigator.navigateSafely(PornHubLibraryRoute(PornHubLibraryKind.FAVORITES.name))
                },
            ).gated(loggedIn, signIn),
            SiteHubEntry(
                key = "subscriptions",
                title = stringResource(R.string.pornhub_subscriptions),
                subtitle = stringResource(R.string.pornhub_subscriptions_summary),
                icon = Icons.Filled.Subscriptions,
                onClick = {
                    navigator.navigateSafely(PornHubLibraryRoute(PornHubLibraryKind.SUBSCRIPTIONS.name))
                },
            ).gated(loggedIn, signIn),
            SiteHubEntry(
                key = "notifications",
                title = stringResource(R.string.pornhub_notifications),
                subtitle = stringResource(R.string.pornhub_notifications_summary),
                icon = Icons.Filled.Notifications,
                onClick = { navigator.navigateSafely(PornHubNotificationsRoute) },
            ).gated(loggedIn, signIn),
        ),
    )
}
