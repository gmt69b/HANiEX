package com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderConstants
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account.PornHoarderAccountScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.account.PornHoarderAccountSettingsScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.browse.PornHoarderTermsScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.history.PornHoarderHistoryScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderHomeScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.home.PornHoarderListScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.search.PornHoarderSearchScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.settings.PornHoarderSettingsScreen
import com.yenaly.han1meviewer.SitesHub.PornHoarder.ui.video.PornHoarderVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries
import kotlinx.serialization.Serializable

@Serializable
object PornHoarderHomeRoute : NavKey

@Serializable
object PornHoarderSettingsHubRoute : NavKey

@Serializable
data class PornHoarderSearchRoute(val query: String? = null) : NavKey

@Serializable
data class PornHoarderVideoRoute(
    val videoCode: String,
    val resumePosition: Long = 0L,
    val profileName: String = "",
    val profilePath: String = "",
) : NavKey

@Serializable
object PornHoarderHistoryRoute : NavKey

@Serializable
data class PornHoarderListRoute(val title: String, val path: String) : NavKey

@Serializable
data class PornHoarderTermsRoute(val title: String, val path: String) : NavKey

@Serializable
object PornHoarderSettingsRoute : NavKey

@Serializable
object PornHoarderAccountRoute : NavKey

@Serializable
object PornHoarderAccountSettingsRoute : NavKey

@Composable
fun PornHoarderNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<PornHoarderHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                PornHoarderHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PornHoarderVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(PornHoarderSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(PornHoarderHistoryRoute) },
                )
            }
        }

        screen<PornHoarderSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<PornHoarderSettingsRoute> {
            PornHoarderSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<PornHoarderSearchRoute> {
            val route = it
            PornHoarderSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHoarderVideoRoute(code))
                },
            )
        }

        screen<PornHoarderVideoRoute> {
            val route = it
            PornHoarderVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                profileName = route.profileName,
                profilePath = route.profilePath,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHoarderVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(PornHoarderSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(PornHoarderListRoute(title, path))
                },
                onNavigateToAccount = {
                    navigator.navigateSafely(PornHoarderAccountRoute)
                },
            )
        }

        screen<PornHoarderListRoute> {
            val route = it
            PornHoarderListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code, profileName, profilePath ->
                    navigator.navigateSafely(
                        PornHoarderVideoRoute(
                            videoCode = code,
                            profileName = profileName,
                            profilePath = profilePath,
                        )
                    )
                },
                onSignIn = {
                    navigator.navigateSafely(PornHoarderAccountRoute)
                },
                onOpenPath = { tabTitle, tabPath ->
                    if (tabPath.substringBefore('?').trimEnd('/').endsWith("/search")) {
                        navigator.navigateSafely(
                            PornHoarderSearchRoute(PornHoarderConstants.searchQueryFromPath(tabPath))
                        )
                    } else {
                        navigator.navigateSafely(PornHoarderListRoute(tabTitle, tabPath))
                    }
                },
            )
        }

        screen<PornHoarderTermsRoute> {
            val route = it
            PornHoarderTermsScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onOpenTerm = { title, path ->
                    navigator.navigateSafely(PornHoarderListRoute(title, path))
                },
            )
        }

        screen<PornHoarderHistoryRoute> {
            PornHoarderHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHoarderVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        screen<PornHoarderAccountRoute> {
            val watchlistTitle = stringResource(R.string.pornhoarder_watchlist)
            val favouritesTitle = stringResource(R.string.pornhoarder_favourite_videos)
            val subscriptionsTitle = stringResource(R.string.pornhoarder_subscriptions)
            PornHoarderAccountScreen(
                onBack = { navigator.goBack() },
                onOpenWatchlist = {
                    navigator.navigateSafely(PornHoarderListRoute(watchlistTitle, "/watchlist/"))
                },
                onOpenFavourites = {
                    navigator.navigateSafely(PornHoarderListRoute(favouritesTitle, "/favourite-videos/"))
                },
                onOpenSubscriptions = {
                    navigator.navigateSafely(PornHoarderListRoute(subscriptionsTitle, "/subscriptions/"))
                },
                onOpenSettings = {
                    navigator.navigateSafely(PornHoarderAccountSettingsRoute)
                },
                onOpenProfile = {
                    // Read the current username inside the click handler: after an in-place
                    // sign-in the route may not have been recomposed yet.
                    val username = com.yenaly.han1meviewer.SitesHub.PornHoarder.common.PornHoarderAuth.currentUsername
                    if (username.isNotBlank()) {
                        navigator.navigateSafely(
                            PornHoarderListRoute(username, "/user/$username/"),
                        )
                    }
                },
            )
        }

        screen<PornHoarderAccountSettingsRoute> {
            PornHoarderAccountSettingsScreen(
                onBack = { navigator.goBack() },
                onSignIn = { navigator.navigateSafely(PornHoarderAccountRoute) },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.PORNHOARDER,
            config = { pornHoarderHubConfig(navigator, activity) },
        )

        globalSettingsEntries(
            activity = activity,
            navigator = navigator,
            homeFallback = SiteProfileRoute,
        )
    }

    SiteNavDisplay(
        navigator = navigator,
        navigationState = navigationState,
        entryProvider = entryProvider,
        modifier = modifier,
    )
}
