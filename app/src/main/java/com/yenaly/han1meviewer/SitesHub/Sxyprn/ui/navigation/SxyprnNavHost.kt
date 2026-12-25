package com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.navigation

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.history.SxyprnHistoryScreen
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home.SxyprnHomeScreen
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.home.SxyprnListScreen
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.search.SxyprnSearchScreen
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.settings.SxyprnSettingsScreen
import com.yenaly.han1meviewer.SitesHub.Sxyprn.ui.video.SxyprnVideoScreen
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.ui.navigation.main.MainDestinationSpec
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object SxyprnHomeRoute : NavKey

@Serializable
object SxyprnSettingsHubRoute : NavKey

@Serializable
data class SxyprnSearchRoute(val query: String? = null) : NavKey

@Serializable
data class SxyprnVideoRoute(val videoCode: String, val resumePosition: Long = 0L) : NavKey

@Serializable
object SxyprnHistoryRoute : NavKey

@Serializable
data class SxyprnListRoute(val title: String, val path: String) : NavKey

@Serializable
object SxyprnSettingsRoute : NavKey

@Composable
fun SxyprnNavHost(
    activity: MainActivity,
    navigator: Navigator,
    navigationState: NavigationState,
    onDestinationChanged: (MainDestinationSpec) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {

    val entryProvider = entryProvider<NavKey> {
        screen<SxyprnHomeRoute> {
            Box(modifier = Modifier.padding(contentPadding)) {
                SxyprnHomeScreen(
                    onNavigateToVideo = { code ->
                        navigator.navigateSafely(SxyprnVideoRoute(code))
                    },
                    onNavigateToSearch = { query ->
                        navigator.navigateSafely(SxyprnSearchRoute(query))
                    },
                    onNavigateToHistory = { navigator.navigateSafely(SxyprnHistoryRoute) },
                )
            }
        }

        screen<SxyprnSettingsHubRoute> {
            SettingsRedirect(navigator)
        }

        screen<SxyprnSettingsRoute> {
            SxyprnSettingsScreen(onBack = { navigator.goBack() })
        }

        screen<SxyprnSearchRoute> {
            val route = it
            SxyprnSearchScreen(
                initialQuery = route.query,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(SxyprnVideoRoute(code))
                },
            )
        }

        screen<SxyprnVideoRoute> {
            val route = it
            SxyprnVideoScreen(
                videoCode = route.videoCode,
                resumePosition = route.resumePosition,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(SxyprnVideoRoute(code))
                },
                onNavigateToSearch = { query ->
                    navigator.navigateSafely(SxyprnSearchRoute(query))
                },
                onNavigateToList = { title, path ->
                    navigator.navigateSafely(SxyprnListRoute(title, path))
                },
            )
        }

        screen<SxyprnListRoute> {
            val route = it
            SxyprnListScreen(
                title = route.title,
                path = route.path,
                onBack = { navigator.goBack() },
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(SxyprnVideoRoute(code))
                },
            )
        }

        screen<SxyprnHistoryRoute> {
            SxyprnHistoryScreen(
                onNavigateToVideo = { code ->
                    navigator.navigateSafely(SxyprnVideoRoute(code))
                },
                onBack = { navigator.goBack() },
            )
        }

        siteHubEntries(
            navigator = navigator,
            site = SiteType.SXYPRN,
            config = { sxyprnHubConfig(navigator, activity) },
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
