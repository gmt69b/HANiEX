package com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubAuth
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubLibraryKind
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.login.rememberPornHubLoginLauncher
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.gated
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

private fun sectionIcon(key: String): ImageVector = when (key) {
    "hottest" -> Icons.Filled.Whatshot
    "newest" -> Icons.Filled.Schedule
    "most-viewed" -> Icons.Filled.Visibility
    "top-rated" -> Icons.Filled.Star
    "longest" -> Icons.Filled.Timer
    else -> Icons.Filled.Category
}

@Composable
fun pornHubHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val loggedIn by PornHubAuth.loggedIn.collectAsStateWithLifecycle()
    // Locked entries open the official sign-in page right away, like the other login sites.
    val signIn = rememberPornHubLoginLauncher()

    // Bottom-nav "Pages" tab: public browse pages first, then the pages that need an account.
    val browsePages = buildList {
        add(
            SiteHubEntry(
                key = "categories",
                title = stringResource(R.string.pornhub_categories),
                icon = Icons.Filled.Category,
                onClick = { navigator.navigateSafely(PornHubCategoriesRoute) },
            )
        )
        add(
            SiteHubEntry(
                key = "pornstars",
                title = stringResource(R.string.pornhub_pornstars),
                icon = Icons.Filled.People,
                onClick = { navigator.navigateSafely(PornHubPerformersRoute) },
            )
        )
        PornHubConstants.SECTIONS.forEach { section ->
            add(
                SiteHubEntry(
                    key = "section-${section.key}",
                    title = section.title,
                    icon = sectionIcon(section.key),
                    onClick = {
                        navigator.navigateSafely(PornHubListRoute(section.title, section.path))
                    },
                )
            )
        }
    }
    val accountPages = listOf(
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
    )

    return standardSiteHubConfig(
        site = SiteType.PORNHUB,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(null, browsePages),
            SiteHubSection(stringResource(R.string.site_drawer_section_account), accountPages),
        ),
        siteLibraryEntries = listOf(
            SiteHubEntry(
                key = "history",
                title = stringResource(R.string.pornhub_history_title),
                subtitle = stringResource(R.string.pornhub_history_summary),
                icon = Icons.Filled.History,
                onClick = { navigator.navigateSafely(PornHubHistoryRoute) },
            ),
        ),
        profileExtraQuickActions = listOf(
            SiteHubEntry(
                key = "account",
                title = stringResource(R.string.pornhub_account_title),
                subtitle = stringResource(R.string.login_status_tap_account),
                icon = Icons.Filled.AccountCircle,
                onClick = { navigator.navigateSafely(PornHubAccountRoute) },
            ),
        ),
    )
}
