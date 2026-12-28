package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.site.SiteHubSection
import com.yenaly.han1meviewer.ui.screen.site.gated
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

private fun pageIcon(key: String): ImageVector = when (key) {
    "movies" -> Icons.Filled.Movie
    "gay" -> Icons.Filled.Category
    "jav-censored", "jav-uncensored" -> Icons.Filled.Language
    "most-viewed" -> Icons.Filled.Visibility
    "most-rating" -> Icons.Filled.Star
    "long" -> Icons.Filled.Timer
    "random" -> Icons.Filled.Shuffle
    "studios" -> Icons.Filled.Business
    "genres" -> Icons.Filled.LocalOffer
    "directors" -> Icons.Filled.Person
    "pornstars" -> Icons.Filled.People
    "years" -> Icons.Filled.CalendarMonth
    "a-z" -> Icons.Filled.GridView
    else -> Icons.Filled.Category
}

@Composable
fun pornHoarderHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    fun entries(sections: List<PornHoarderConstants.Section>) = sections.map { section ->
        SiteHubEntry(
            key = section.key,
            title = section.title,
            icon = pageIcon(section.key),
            onClick = {
                val route = if (PornHoarderConstants.isTermsPath(section.path)) {
                    PornHoarderTermsRoute(section.title, section.path)
                } else {
                    PornHoarderListRoute(section.title, section.path)
                }
                navigator.navigateSafely(route)
            },
        )
    }

    val loggedIn by PornHoarderAuth.loggedIn.collectAsStateWithLifecycle()
    val watchlistTitle = stringResource(R.string.pornhoarder_watchlist)
    val favouritesTitle = stringResource(R.string.pornhoarder_favourite_videos)
    val subscriptionsTitle = stringResource(R.string.pornhoarder_subscriptions)
    val watchlistRoute = PornHoarderListRoute(watchlistTitle, "/watchlist/")
    val favouritesRoute = PornHoarderListRoute(favouritesTitle, "/favourite-videos/")
    val subscriptionsRoute = PornHoarderListRoute(subscriptionsTitle, "/subscriptions/")

    // Gated account lists keep their destination so signed-out users see the shared lock
    // screen with a direct sign-in button.
    val myLibrary = listOf(
        SiteHubEntry(
            key = "watchlist",
            title = watchlistTitle,
            icon = Icons.Filled.Bookmark,
            onClick = { navigator.navigateSafely(watchlistRoute) },
        ).gated(loggedIn) { navigator.navigateSafely(watchlistRoute) },
        SiteHubEntry(
            key = "favourite_videos",
            title = favouritesTitle,
            icon = Icons.Filled.Favorite,
            onClick = { navigator.navigateSafely(favouritesRoute) },
        ).gated(loggedIn) { navigator.navigateSafely(favouritesRoute) },
        SiteHubEntry(
            key = "subscriptions_feed",
            title = subscriptionsTitle,
            subtitle = stringResource(R.string.pornhoarder_subscriptions_feed_hint),
            icon = Icons.Filled.Subscriptions,
            onClick = { navigator.navigateSafely(subscriptionsRoute) },
        ).gated(loggedIn) { navigator.navigateSafely(subscriptionsRoute) },
    )
    val accountSettings = SiteHubEntry(
        key = "account_settings",
        title = stringResource(R.string.pornhoarder_account_settings),
        subtitle = stringResource(R.string.pornhoarder_account_settings_summary),
        icon = Icons.Filled.Settings,
        onClick = { navigator.navigateSafely(PornHoarderAccountSettingsRoute) },
    ).gated(loggedIn) { navigator.navigateSafely(PornHoarderAccountRoute) }
    val account = SiteHubEntry(
        key = "account",
        title = stringResource(R.string.pornhoarder_account_title),
        subtitle = stringResource(R.string.login_status_tap_account),
        icon = Icons.Filled.AccountCircle,
        onClick = { navigator.navigateSafely(PornHoarderAccountRoute) },
    )

    return standardSiteHubConfig(
        site = SiteType.PORNHOARDER,
        navigator = navigator,
        activity = activity,
        subscriptionSections = listOf(
            SiteHubSection(
                title = null,
                entries = listOf(
                    SiteHubEntry(
                        key = "subscriptions_feed",
                        title = subscriptionsTitle,
                        subtitle = stringResource(R.string.pornhoarder_subscriptions_feed_hint),
                        icon = Icons.Filled.Subscriptions,
                        onClick = { navigator.navigateSafely(subscriptionsRoute) },
                    ).gated(
                        loggedIn = loggedIn,
                        // Keep the destination so the gated list shows the shared lock page.
                        onLogin = { navigator.navigateSafely(subscriptionsRoute) },
                    ),
                ),
            ),
            SiteHubSection(
                stringResource(R.string.pornhoarder_pages_browse),
                entries(PornHoarderConstants.BROWSE_PAGES),
            ),
            SiteHubSection(
                stringResource(R.string.pornhoarder_pages_indexes),
                entries(PornHoarderConstants.INDEX_PAGES),
            ),
        ),
        extraLibrarySections = listOf(
            SiteHubSection(stringResource(R.string.pornhoarder_my_library), myLibrary),
        ),
        profileExtraQuickActions = listOf(account, accountSettings),
    )
}
