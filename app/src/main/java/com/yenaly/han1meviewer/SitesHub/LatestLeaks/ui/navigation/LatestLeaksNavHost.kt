package com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.history.LatestLeaksHistoryScreen
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home.LatestLeaksHomeScreen
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.home.LatestLeaksListScreen
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.search.LatestLeaksSearchScreen
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.settings.LatestLeaksSettingsScreen
import com.yenaly.han1meviewer.SitesHub.LatestLeaks.ui.video.LatestLeaksVideoScreen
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
object LatestLeaksHomeRoute : NavKey

@Serializable
object LatestLeaksSettingsHubRoute : NavKey

@Serializable
data class LatestLeaksSearchRoute(val query: String? = null) : NavKey

@Serializable
data class LatestLeaksVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object LatestLeaksHistoryRoute : NavKey

@Serializable
data class LatestLeaksListRoute(val title: String, val path: String) : NavKey

@Serializable
object LatestLeaksSettingsRoute : NavKey

@Composable
fun LatestLeaksNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<LatestLeaksHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                LatestLeaksHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(LatestLeaksVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(LatestLeaksSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(LatestLeaksHistoryRoute) },
                )
            }
        }

        screen<LatestLeaksSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<LatestLeaksSettingsRoute> {
            LatestLeaksSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<LatestLeaksSearchRoute> {
            val route = it
            LatestLeaksSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(LatestLeaksVideoRoute(code))
                },
            )
        }

        screen<LatestLeaksVideoRoute> {
            val route = it
            LatestLeaksVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(LatestLeaksVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(LatestLeaksSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(LatestLeaksListRoute(title, path))
                },
            )
        }

        screen<LatestLeaksListRoute> {
            val route = it
            LatestLeaksListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(LatestLeaksVideoRoute(code))
                },
            )
        }

        screen<LatestLeaksHistoryRoute> {
            LatestLeaksHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(LatestLeaksVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.LATESTLEAKS,
            config = { latestLeaksHubConfig(navigator, activity) },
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
