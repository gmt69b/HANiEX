package com.yenaly.han1meviewer.SitesHub.PornHub.ui.navigation

import com.yenaly.han1meviewer.ui.navigation.settings.SettingsRedirect
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.navigation.Navigator
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.ui.navigation.NavigationState
import com.yenaly.han1meviewer.ui.navigation.SiteNavDisplay
import com.yenaly.han1meviewer.ui.navigation.screen
import com.yenaly.han1meviewer.ui.navigation.settings.globalSettingsEntries
import com.yenaly.han1meviewer.ui.screen.site.siteHubEntries

import com.yenaly.han1meviewer.ui.navigation.site.SiteProfileRoute
import com.yenaly.han1meviewer.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.account.PornHubAccountScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.history.PornHubHistoryScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubCategoriesScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubHomeScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.home.PornHubListScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.common.PornHubConstants
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.performers.PornHubPerformersScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.profile.PornHubProfileScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubLibraryKind
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubLibraryScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.library.PornHubNotificationsScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.search.PornHubSearchScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.settings.PornHubSettingsScreen
import com.yenaly.han1meviewer.SitesHub.PornHub.ui.video.PornHubVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object PornHubHomeRoute : NavKey

@Serializable
object PornHubSettingsHubRoute : NavKey

@Serializable
data class PornHubSearchRoute(val query: String? = null) : NavKey

@Serializable
data class PornHubVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object PornHubHistoryRoute : NavKey

@Serializable
object PornHubSettingsRoute : NavKey

/** A category (`/video?c=5`) or performer / channel page (`/pornstar/name`). */
@Serializable
data class PornHubListRoute(val title: String, val path: String) : NavKey

@Serializable
object PornHubCategoriesRoute : NavKey

/** The `/pornstars` index. */
@Serializable
object PornHubPerformersRoute : NavKey

@Serializable
object PornHubAccountRoute : NavKey

/** Liked videos, subscription feed or favourites; [kind] is a `PornHubLibraryKind` name. */
@Serializable
data class PornHubLibraryRoute(val kind: String) : NavKey

@Serializable
object PornHubNotificationsRoute : NavKey

@Composable
fun PornHubNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<PornHubHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                PornHubHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PornHubVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(PornHubSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(PornHubHistoryRoute) },
                    onNavigateToCategories = { navigator.navigateSafely(PornHubCategoriesRoute) },
                )
            }
        }

        screen<PornHubSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<PornHubSettingsRoute> {
            PornHubSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<PornHubSearchRoute> {
            val route = it
            PornHubSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHubVideoRoute(code))
                },
            )
        }

        screen<PornHubVideoRoute> {
            val route = it
            PornHubVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHubVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(PornHubSearchRoute(query))
                },
                onNavigateToProfile = { title, path ->
                    navigator.navigateSafely(PornHubListRoute(title, path))
                },
            )
        }

        screen<PornHubAccountRoute> {
            PornHubAccountScreen(onBack = { navigator.goBack() })
        }

        screen<PornHubLibraryRoute> {
            val route = it
            PornHubLibraryScreen(
                kind = PornHubLibraryKind.from(route.kind),
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHubVideoRoute(code))
                },
            )
        }

        screen<PornHubNotificationsRoute> {
            PornHubNotificationsScreen(
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHubVideoRoute(code))
                },
                onNavigateToProfile = { title, path ->
                    navigator.navigateSafely(PornHubListRoute(title, path))
                },
            )
        }

        screen<PornHubCategoriesRoute> {
            PornHubCategoriesScreen(
                onBack = { navigator.goBack() },
                onOpen = { category ->
                    navigator.navigateSafely(PornHubListRoute(category.title, category.path))
                },
            )
        }

        screen<PornHubListRoute> {
            val route = it
            if (PornHubConstants.isProfilePath(route.path)) {
                // Performer / channel / member: cover, counts, subscribe and Videos / GIFs / About tabs.
                PornHubProfileScreen(
                    title = route.title,
                    path = route.path,
                    onBack = { navigator.goBack() },
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PornHubVideoRoute(code))
                    },
                )
            } else {
                PornHubListScreen(
                    title = route.title,
                    path = route.path,
                    onBack = { navigator.goBack() },
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(PornHubVideoRoute(code))
                    },
                )
            }
        }

        screen<PornHubPerformersRoute> {
            PornHubPerformersScreen(
                onBack = { navigator.goBack() },
                onOpenProfile = { name, path ->
                    navigator.navigateSafely(PornHubListRoute(name, path))
                },
            )
        }

        screen<PornHubHistoryRoute> {
            PornHubHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(PornHubVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.PORNHUB,
            config = { pornHubHubConfig(navigator, activity) },
        )

        globalSettingsEntries(
            activity = activity,
            navigator = navigator,
            homeFallback = SiteProfileRoute,
        )
    }

    CompositionLocalProvider(
        LocalPornHubChannelOpener provides { name: String, path: String ->
            navigator.navigateSafely(PornHubListRoute(name, path))
        },
    ) {
        SiteNavDisplay(
            navigator = navigator,
            navigationState = navigationState,
            entryProvider = entryProvider,
            modifier = modifier,
        )
    }
}
