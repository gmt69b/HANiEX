package com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.browse.XXXParodyHDTermsScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.history.XXXParodyHDHistoryScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.XXXParodyHDHomeScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.home.XXXParodyHDListScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.search.XXXParodyHDSearchScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.settings.XXXParodyHDSettingsScreen
import com.yenaly.han1meviewer.SitesHub.XXXParodyHD.ui.video.XXXParodyHDVideoScreen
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
object XXXParodyHDHomeRoute : NavKey

@Serializable
object XXXParodyHDSettingsHubRoute : NavKey

@Serializable
data class XXXParodyHDSearchRoute(val query: String? = null) : NavKey

@Serializable
data class XXXParodyHDVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object XXXParodyHDHistoryRoute : NavKey

@Serializable
data class XXXParodyHDListRoute(val title: String, val path: String) : NavKey

@Serializable
data class XXXParodyHDTermsRoute(val title: String, val path: String) : NavKey

@Serializable
object XXXParodyHDSettingsRoute : NavKey

@Composable
fun XXXParodyHDNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<XXXParodyHDHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                XXXParodyHDHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(XXXParodyHDVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(XXXParodyHDSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(XXXParodyHDHistoryRoute) },
                )
            }
        }

        screen<XXXParodyHDSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<XXXParodyHDSettingsRoute> {
            XXXParodyHDSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<XXXParodyHDSearchRoute> {
            val route = it
            XXXParodyHDSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XXXParodyHDVideoRoute(code))
                },
            )
        }

        screen<XXXParodyHDVideoRoute> {
            val route = it
            XXXParodyHDVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XXXParodyHDVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(XXXParodyHDSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(XXXParodyHDListRoute(title, path))
                },
            )
        }

        screen<XXXParodyHDListRoute> {
            val route = it
            XXXParodyHDListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XXXParodyHDVideoRoute(code))
                },
            )
        }

        screen<XXXParodyHDTermsRoute> {
            val route = it
            XXXParodyHDTermsScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onOpenTerm = { title, path ->
                    navigator.navigateSafely(XXXParodyHDListRoute(title, path))
                },
            )
        }

        screen<XXXParodyHDHistoryRoute> {
            XXXParodyHDHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(XXXParodyHDVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.XXXPARODYHD,
            config = { xxxParodyHdHubConfig(navigator, activity) },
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
