package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.local.StrawberryProfileCache
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.screen.site.SiteHubConfig
import com.yenaly.han1meviewer.ui.screen.site.SiteHubEntry
import com.yenaly.han1meviewer.ui.screen.main.siteLoginStatus
import com.yenaly.han1meviewer.ui.screen.site.gated
import com.yenaly.han1meviewer.ui.screen.site.standardSiteHubConfig

@Composable
fun strawberryHubConfig(navigator: Navigator, activity: MainActivity): SiteHubConfig {
    val loggedIn = siteLoginStatus(LocalContext.current, SiteType.STRAWBERRY).loggedIn
    return standardSiteHubConfig(
        site = SiteType.STRAWBERRY,
        navigator = navigator,
        activity = activity,
        siteLibraryEntries = listOf(
            SiteHubEntry(
                key = "new",
                title = stringResource(R.string.strawberry_new),
                icon = Icons.Filled.NewReleases,
                onClick = { navigator.navigateSafely(StrawberryListingRoute(StrawberryListingKind.NEW)) },
            ),
            SiteHubEntry(
                key = "popular",
                title = stringResource(R.string.strawberry_popular),
                icon = Icons.Filled.Whatshot,
                onClick = { navigator.navigateSafely(StrawberryListingRoute(StrawberryListingKind.POPULAR)) },
            ),
            SiteHubEntry(
                key = "top",
                title = stringResource(R.string.strawberry_top),
                icon = Icons.Filled.EmojiEvents,
                onClick = { navigator.navigateSafely(StrawberryListingRoute(StrawberryListingKind.TOP)) },
            ),
            SiteHubEntry(
                key = "feed",
                title = stringResource(R.string.strawberry_feed),
                subtitle = stringResource(R.string.strawberry_feed_subtitle),
                icon = Icons.Filled.Subscriptions,
                onClick = { navigator.navigateSafely(StrawberryListingRoute(StrawberryListingKind.SHARE)) },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "tape",
                title = stringResource(R.string.strawberry_tape),
                icon = Icons.Filled.Image,
                onClick = { navigator.navigateSafely(StrawberryListingRoute(StrawberryListingKind.TAPE)) },
            ),
            SiteHubEntry(
                key = "categories",
                title = stringResource(R.string.strawberry_categories),
                subtitle = stringResource(R.string.strawberry_categories_subtitle),
                icon = Icons.Filled.Category,
                onClick = { navigator.navigateSafely(StrawberryCategoriesRoute) },
            ),
            SiteHubEntry(
                key = "search",
                title = stringResource(R.string.search),
                icon = Icons.Filled.Search,
                onClick = { navigator.navigateSafely(StrawberrySearchRoute()) },
            ),
            SiteHubEntry(
                key = "announcements",
                title = stringResource(R.string.strawberry_announcements_title),
                subtitle = stringResource(R.string.strawberry_announcements_subtitle),
                icon = Icons.Filled.Campaign,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.NEWS))
                },
            ),
            SiteHubEntry(
                key = "online",
                title = stringResource(R.string.strawberry_online_users),
                icon = Icons.Filled.People,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.ONLINE_USERS))
                },
            ),
            SiteHubEntry(
                key = "contests",
                title = stringResource(R.string.strawberry_contests),
                icon = Icons.Filled.EmojiEvents,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.COMPETITIONS))
                },
            ),
            SiteHubEntry(
                key = "rules",
                title = stringResource(R.string.strawberry_rules),
                icon = Icons.Filled.Gavel,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.RULES))
                },
            ),
            SiteHubEntry(
                key = "about",
                title = stringResource(R.string.strawberry_about),
                icon = Icons.Filled.Info,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.ABOUT))
                },
            ),
            SiteHubEntry(
                key = "chat",
                title = stringResource(R.string.drawer_chat),
                subtitle = stringResource(R.string.strawberry_chat_subtitle),
                icon = Icons.AutoMirrored.Filled.Chat,
                onClick = { navigator.navigateSafely(StrawberryChatRoute) },
            ),
        ),
        profileExtraQuickActions = listOfNotNull(
            StrawberryProfileCache.instance().getCurrentUsername()?.let { id ->
                SiteHubEntry(
                    key = "my_profile",
                    title = stringResource(R.string.strawberry_my_profile),
                    icon = Icons.Filled.Person,
                    onClick = { navigator.navigateSafely(StrawberryUserRoute(id)) },
                ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) }
            },
            SiteHubEntry(
                key = "site_settings",
                title = stringResource(R.string.strawberry_account_settings),
                subtitle = stringResource(R.string.strawberry_account_settings_sub),
                icon = Icons.Filled.Settings,
                onClick = { navigator.navigateSafely(StrawberrySiteSettingsRoute) },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "notifications",
                title = stringResource(R.string.strawberry_notifications),
                icon = Icons.Filled.Notifications,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.NOTIFICATIONS))
                },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "mail",
                title = stringResource(R.string.strawberry_messages),
                icon = Icons.Filled.Mail,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.MAIL))
                },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "support",
                title = stringResource(R.string.strawberry_support),
                icon = Icons.Filled.Mail,
                onClick = {
                    navigator.navigateSafely(StrawberryPageRoute(StrawberryConstants.Paths.SUPPORT_DIALOG))
                },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "account",
                title = stringResource(R.string.drawer_account_session),
                subtitle = stringResource(R.string.strawberry_account_subtitle),
                icon = Icons.Filled.AccountCircle,
                onClick = { navigator.navigateSafely(StrawberryAccountSettingsRoute) },
            ).gated(loggedIn) { navigator.navigateSafely(StrawberryCookieRoute) },
            SiteHubEntry(
                key = "cookies",
                title = stringResource(R.string.drawer_cookies_sign_in),
                subtitle = stringResource(R.string.strawberry_cookies_subtitle),
                icon = Icons.Filled.Lock,
                onClick = { navigator.navigateSafely(StrawberryCookieRoute) },
            ),
        ),
    )
}
